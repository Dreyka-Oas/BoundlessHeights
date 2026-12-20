package oas.dreyka.boundlessheights.server;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.shorts.ShortIterator;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.cube.ChunkPlace;
import oas.dreyka.boundlessheights.cube.ColumnScan;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.CubeContents;
import oas.dreyka.boundlessheights.cube.LevelCubes;
import oas.dreyka.boundlessheights.cube.WideHeightmap;
import oas.dreyka.boundlessheights.cube.WidePos;
import oas.dreyka.boundlessheights.gen.DeepGenerator;
import oas.dreyka.boundlessheights.light.CubeArrivals;
import oas.dreyka.boundlessheights.net.ColumnMessage;
import oas.dreyka.boundlessheights.net.CubeMessage;
import oas.dreyka.boundlessheights.net.FloorMessage;
import oas.dreyka.boundlessheights.net.LayerBytes;
import oas.dreyka.boundlessheights.net.LightMessage;
import oas.dreyka.boundlessheights.net.Network;

/**
 * Loads, makes, saves, ticks and sends the cubes of one world.
 *
 * <p>Everything here runs on the world thread, except reading files and making ground, which run on workers and come
 * back through {@link #ready}.
 */
public final class ServerCubes extends LevelCubes {
    /** A cube touched by the game itself, with no player near, stays this long. */
    private static final int KEEP_TICKS = 200;
    private static final int SWEEP_TICKS = 20;
    private static final int MAX_IN_FLIGHT = 512;
    private static final int INSTALLS_PER_TICK = 96;

    private record Ready(CubeColumn column, int y, CubeData data) {
    }

    private final ServerLevel level;
    private final Map<ServerPlayer, PlayerView> views = new LinkedHashMap<>();
    private final Long2ObjectOpenHashMap<CubeColumn> active = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet inFlight = new LongOpenHashSet();
    private final ConcurrentLinkedQueue<Ready> ready = new ConcurrentLinkedQueue<>();
    private final Map<CubeColumn, List<Cube>> waitingForLight = new LinkedHashMap<>();
    private final Set<CubeColumn> changedHeights = new ObjectOpenHashSet<>();
    private final Long2ObjectOpenHashMap<ShortOpenHashSet> changedBlocks = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet changedLight = new LongOpenHashSet();
    /** Light last shown to the players, sky then block: the same object means nothing new to send. */
    private final Long2ObjectOpenHashMap<DataLayer[]> shownLight = new Long2ObjectOpenHashMap<>();
    private DeepGenerator generator;
    private CubeStore store;

    public ServerCubes(ServerLevel level) {
        super(level);
        this.level = level;
    }

    /** Called once the world is fully built. */
    public void open(Path folder, String worldName) {
        generator = DeepGenerator.forLevel(level);
        setFloor(generator == null ? null : generator.rock());
        store = new CubeStore(level, worldName, folder.resolve("boundlessheights"));
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    ServerLevel serverLevel() {
        return level;
    }

    MinecraftServer server() {
        return level.getServer();
    }

    private boolean exists(CubeColumn column, int sectionY) {
        return Math.abs(sectionY) < WidePos.SECTION_LIMIT
            && (column.stored().contains(sectionY) || generator != null && sectionY < minSection());
    }

    // Loading

    @Override
    protected LevelChunkSection load(CubeColumn column, int sectionY) {
        if (store == null || !exists(column, sectionY)) {
            return null;
        }
        ChunkPos pos = column.chunk().getPos();
        CompoundTag tag = column.stored().contains(sectionY) ? store.read(ChunkPlace.x(pos), sectionY, ChunkPlace.z(pos)).join() : null;
        CubeData data = build(pos, sectionY, tag);
        if (data == null) {
            return null;
        }
        data.cube().keepUntil(level.getGameTime() + KEEP_TICKS);
        install(column, data);
        return data.cube().section();
    }

    /** Starts loading a cube in the background. Returns false when there is nothing to load there. */
    boolean request(CubeColumn column, int sectionY) {
        if (!exists(column, sectionY)) {
            return false;
        }
        ChunkPos pos = column.chunk().getPos();
        long key = SectionPos.asLong(ChunkPlace.x(pos), sectionY, ChunkPlace.z(pos));
        if (inFlight.size() >= MAX_IN_FLIGHT || !inFlight.add(key)) {
            return true;
        }
        CompletableFuture<CompoundTag> saved = column.stored().contains(sectionY)
            ? store.read(ChunkPlace.x(pos), sectionY, ChunkPlace.z(pos))
            : CompletableFuture.completedFuture(null);
        saved.thenApplyAsync(tag -> build(pos, sectionY, tag), Game.workers())
            .whenComplete((data, error) -> ready.add(new Ready(column, sectionY, data)));
        return true;
    }

    /** Any thread. Null when the cube was announced but nothing readable is left of it. */
    private CubeData build(ChunkPos pos, int sectionY, CompoundTag tag) {
        CubeData data = tag == null ? null : CubeData.read(level, sectionY, tag);
        if (data != null || generator == null || sectionY >= minSection()) {
            return data;
        }
        LevelChunkSection section = Game.emptySection(level);
        generator.fill(section, ChunkPlace.x(pos), sectionY, ChunkPlace.z(pos));
        return CubeData.of(new Cube(sectionY, section));
    }

    private void installReady() {
        for (int i = 0; i < INSTALLS_PER_TICK; i++) {
            Ready next = ready.poll();
            if (next == null) {
                return;
            }
            CubeColumn column = next.column();
            ChunkPos pos = column.chunk().getPos();
            inFlight.remove(SectionPos.asLong(ChunkPlace.x(pos), next.y(), ChunkPlace.z(pos)));
            if (column.peek(next.y()) != null || level.getChunkSource().getChunkNow(ChunkPlace.x(pos), ChunkPlace.z(pos)) != column.chunk()) {
                continue;
            }
            if (next.data() != null) {
                install(column, next.data());
            } else if (next.y() > maxSection()) {
                column.stored().remove(next.y());
            }
        }
    }

    private void install(CubeColumn column, CubeData data) {
        Cube cube = data.cube();
        ChunkPos chunk = column.chunk().getPos();
        column.put(cube);
        active.put(ChunkPlace.key(chunk), column);
        SectionPos pos = SectionPos.of(chunk, cube.y());
        var changedSky = ColumnScan.include(column, cube);
        if (!changedSky.isEmpty()) {
            changedHeights.add(column);
        }
        data.restoreInto(level, column.chunk());
        level.getPoiManager().checkConsistencyWithBlocks(pos, cube.section());
        if (cube.section().hasOnlyAir()) {
            cube.setLit();
        } else {
            ((CubeArrivals) level.getLightEngine()).boundlessheights$cubeLoaded(pos, cube.section());
            waitingForLight.computeIfAbsent(column, key -> new ArrayList<>()).add(cube);
        }
        int[] sky = column.sky();
        for (int index : changedSky) {
            int y = sky[index] == Integer.MIN_VALUE ? pos.minBlockY() : sky[index];
            level.getLightEngine().checkBlock(new BlockPos(pos.minBlockX() + (index & 15), y, pos.minBlockZ() + (index >> 4)));
        }
    }

    @Override
    protected Cube create(CubeColumn column, int sectionY) {
        Cube cube = super.create(column, sectionY);
        active.put(ChunkPlace.key(column.chunk().getPos()), column);
        changedHeights.add(column);
        return cube;
    }

    @Override
    public void onChanged(CubeColumn column, Cube cube, BlockPos pos) {
        cube.setUnsaved(true);
        cube.keepUntil(level.getGameTime() + KEEP_TICKS);
        column.stored().add(cube.y());
    }

    // Saving and unloading

    private void save(CubeColumn column, Cube cube) {
        if (!cube.isUnsaved() && !hasLivingContent(column, cube)) {
            return;
        }
        ChunkPos pos = column.chunk().getPos();
        store.write(ChunkPlace.x(pos), cube.y(), ChunkPlace.z(pos), CubeData.write(level, column.chunk(), cube));
        cube.setUnsaved(false);
    }

    /** Chests, furnaces and planned ticks change without any block changing. */
    private static boolean hasLivingContent(CubeColumn column, Cube cube) {
        return column.stored().contains(cube.y())
            && (column.chunk().getBlockTicks().count() > 0 || column.chunk().getFluidTicks().count() > 0
                || !CubeContents.blockEntitiesIn(column.chunk(), cube.y()).isEmpty());
    }

    private void unload(CubeColumn column, Cube cube) {
        save(column, cube);
        SectionPos pos = SectionPos.of(column.chunk().getPos(), cube.y());
        CubeContents.removeFrom(column.chunk(), cube.y());
        column.remove(cube.y());
        ((PoiSections<?>) level.getPoiManager()).boundlessheights$forget(pos.asLong());
        level.getLightEngine().updateSectionStatus(pos, true);
        shownLight.remove(pos.asLong());
    }

    /** The whole chunk leaves memory. */
    public void unloadColumn(LevelChunk chunk) {
        CubeColumn column = active.remove(ChunkPlace.key(chunk.getPos()));
        if (column != null) {
            for (Cube cube : List.copyOf(column.cubes())) {
                unload(column, cube);
            }
            waitingForLight.remove(column);
            changedHeights.remove(column);
        }
    }

    public void saveAll(boolean flush) {
        for (CubeColumn column : active.values()) {
            for (Cube cube : column.cubes()) {
                save(column, cube);
            }
        }
        if (flush && store != null) {
            store.flush();
        }
    }

    public void close() {
        if (store != null) {
            store.close();
        }
    }

    private void sweep() {
        long now = level.getGameTime();
        int turn = (int) Math.floorMod(now, (long) SWEEP_TICKS);
        List<CubeColumn> emptied = new ArrayList<>();
        for (Long2ObjectMap.Entry<CubeColumn> entry : active.long2ObjectEntrySet()) {
            if (Math.floorMod(Long.hashCode(entry.getLongKey() * 0x9E3779B97F4A7C15L), SWEEP_TICKS) != turn) {
                continue;
            }
            CubeColumn column = entry.getValue();
            ChunkPos pos = column.chunk().getPos();
            for (Cube cube : List.copyOf(column.cubes())) {
                if (cube.keepUntil() < now && !isNearPlayer(ChunkPlace.x(pos), cube.y(), ChunkPlace.z(pos))) {
                    unload(column, cube);
                }
            }
            if (column.isEmpty()) {
                emptied.add(column);
            }
        }
        for (CubeColumn column : emptied) {
            active.remove(ChunkPlace.key(column.chunk().getPos()));
        }
        if (turn == 0) {
            views.values().forEach(PlayerView::prune);
            shownLight.keySet().removeIf((long key) -> !isKnown(key));
        }
    }

    private boolean isNearPlayer(int x, int y, int z) {
        for (PlayerView view : views.values()) {
            if (view.keeps(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    private boolean isKnown(long section) {
        for (PlayerView view : views.values()) {
            if (view.knows(SectionPos.x(section), SectionPos.y(section), SectionPos.z(section))) {
                return true;
            }
        }
        return false;
    }

    // Ticking

    public void tick() {
        updateViews();
        installReady();
        sweep();
        waitingForLight.forEach((column, cubes) -> {
            ChunkPos pos = column.chunk().getPos();
            Game.afterLight(level, ChunkPlace.x(pos), ChunkPlace.z(pos), () -> cubes.forEach(Cube::setLit));
        });
        waitingForLight.clear();
        sendChanges();
    }

    private void updateViews() {
        views.keySet().removeIf(player -> player.isRemoved() || player.level() != level);
        for (ServerPlayer player : level.players()) {
            PlayerView view = views.get(player);
            if (view == null) {
                view = new PlayerView(this, player);
                views.put(player, view);
                Network.send(player, FloorMessage.of(level.dimension(), floor()));
            }
            view.update();
        }
    }

    /** Grass, crops, leaves and lava of the cubes, with the same odds as in normal sections. */
    public void randomTicks(LevelChunk chunk, int speed) {
        CubeColumn column = active.get(ChunkPlace.key(chunk.getPos()));
        if (column == null) {
            return;
        }
        RandomSource random = level.getRandom();
        for (Cube cube : column.cubes()) {
            LevelChunkSection section = cube.section();
            if (!section.isRandomlyTicking()) {
                continue;
            }
            BlockPos origin = SectionPos.of(chunk.getPos(), cube.y()).origin();
            for (int i = 0; i < speed; i++) {
                int bits = random.nextInt();
                int x = bits & 15;
                int y = bits >> 8 & 15;
                int z = bits >> 16 & 15;
                BlockState state = section.getBlockState(x, y, z);
                FluidState fluid = state.getFluidState();
                if (state.isRandomlyTicking()) {
                    state.randomTick(level, origin.offset(x, y, z), random);
                }
                if (fluid.isRandomlyTicking()) {
                    fluid.randomTick(level, origin.offset(x, y, z), random);
                }
            }
        }
    }

    /** Creatures and objects high above or far below everyone wait, instead of keeping cubes loaded for nothing. */
    public boolean mayTick(Entity entity) {
        if (entity instanceof ServerPlayer || !isOutsideBlock(entity.getBlockY())) {
            return true;
        }
        SectionPos pos = SectionPos.of(entity);
        return entity.hasExactlyOnePlayerPassenger() || isNearPlayer(pos.x(), pos.y(), pos.z());
    }

    /** How far above or below a player things are still shown. */
    public int verticalSight() {
        return Math.max(level.getHeight(), (Settings.verticalDistance() + PlayerView.MARGIN) * 16);
    }

    // Sending

    public void forgetColumn(ServerPlayer player, ChunkPos chunk) {
        PlayerView view = views.get(player);
        if (view != null) {
            view.forgetColumn(ChunkPlace.key(chunk));
        }
    }

    /** Returns true when the change is in a cube, so the game's own code must not handle it. */
    public boolean blockChanged(BlockPos pos) {
        if (!isOutsideBlock(pos.getY())) {
            return false;
        }
        changedBlocks.computeIfAbsent(SectionPos.asLong(pos), key -> new ShortOpenHashSet()).add(SectionPos.sectionRelativePos(pos));
        return true;
    }

    public void lightChanged(SectionPos pos) {
        if (isOutside(pos.y())) {
            changedLight.add(pos.asLong());
        }
    }

    void sendHeights(ServerPlayer player, CubeColumn column) {
        if (column.sky() != null) {
            Network.send(player, heightsOf(column));
        }
    }

    private static ColumnMessage heightsOf(CubeColumn column) {
        Map<Heightmap.Types, int[]> heights = new EnumMap<>(Heightmap.Types.class);
        for (Map.Entry<Heightmap.Types, Heightmap> entry : column.chunk().getHeightmaps()) {
            int[] wide = ((WideHeightmap) entry.getValue()).boundlessheights$wide();
            if (wide != null && entry.getKey().sendToClient()) {
                heights.put(entry.getKey(), wide.clone());
            }
        }
        ChunkPos pos = column.chunk().getPos();
        return new ColumnMessage(ChunkPlace.x(pos), ChunkPlace.z(pos), column.sky().clone(), heights);
    }

    /** Sends a cube with its light, or only the light when there are no blocks. Returns false when there was neither. */
    boolean sendSection(ServerPlayer player, CubeColumn column, int sectionY, Cube cube) {
        ChunkPos chunk = column.chunk().getPos();
        SectionPos pos = SectionPos.of(chunk, sectionY);
        DataLayer sky = layer(LightLayer.SKY, pos);
        DataLayer light = layer(LightLayer.BLOCK, pos);
        if (sky != null || light != null) {
            shownLight.putIfAbsent(pos.asLong(), new DataLayer[] {sky, light});
        }
        if (cube != null) {
            Network.send(player, new CubeMessage(ChunkPlace.x(chunk), sectionY, ChunkPlace.z(chunk), CubeMessage.bytesOf(cube.section()),
                LayerBytes.copy(sky), LayerBytes.copy(light), entitiesOf(column.chunk(), sectionY)));
            return true;
        }
        if (sky != null || light != null) {
            Network.send(player, new LightMessage(ChunkPlace.x(chunk), sectionY, ChunkPlace.z(chunk), LayerBytes.copy(sky), LayerBytes.copy(light)));
            return true;
        }
        return false;
    }

    private DataLayer layer(LightLayer type, SectionPos pos) {
        return level.getLightEngine().getLayerListener(type).getDataLayerData(pos);
    }

    private List<CubeMessage.Entity> entitiesOf(LevelChunk chunk, int sectionY) {
        List<CubeMessage.Entity> entities = new ArrayList<>();
        for (BlockPos pos : CubeContents.blockEntitiesIn(chunk, sectionY)) {
            BlockEntity entity = chunk.getBlockEntities().get(pos);
            int place = (pos.getY() & 15) << 8 | (pos.getZ() & 15) << 4 | pos.getX() & 15;
            entities.add(new CubeMessage.Entity(place, entity.getType(), Game.shownData(entity)));
        }
        return entities;
    }

    private void sendChanges() {
        for (CubeColumn column : changedHeights) {
            ChunkPos pos = column.chunk().getPos();
            ColumnMessage heights = null;
            for (PlayerView view : views.values()) {
                if (view.knowsColumn(ChunkPlace.x(pos), ChunkPlace.z(pos)) && column.sky() != null) {
                    heights = heights == null ? heightsOf(column) : heights;
                    Network.send(view.player(), heights);
                }
            }
        }
        changedHeights.clear();
        for (Long2ObjectMap.Entry<ShortOpenHashSet> entry : changedBlocks.long2ObjectEntrySet()) {
            List<ServerPlayer> players = playersKnowing(entry.getLongKey());
            if (!players.isEmpty()) {
                sendBlocks(players, SectionPos.of(entry.getLongKey()), entry.getValue());
            }
        }
        changedBlocks.clear();
        sendLight();
    }

    private void sendBlocks(List<ServerPlayer> players, SectionPos section, ShortOpenHashSet changes) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(section.x(), section.z());
        Cube cube = chunk == null ? null : CubeColumn.of(chunk).peek(section.y());
        if (cube == null) {
            return;
        }
        if (changes.size() == 1) {
            BlockPos pos = section.relativeToBlockPos(changes.iterator().nextShort());
            send(players, new ClientboundBlockUpdatePacket(pos, chunk.getBlockState(pos)));
        } else {
            send(players, new ClientboundSectionBlocksUpdatePacket(section, changes, cube.section()));
        }
        ShortIterator iterator = changes.iterator();
        while (iterator.hasNext()) {
            BlockPos pos = section.relativeToBlockPos(iterator.nextShort());
            BlockEntity entity = chunk.getBlockState(pos).hasBlockEntity() ? level.getBlockEntity(pos) : null;
            Packet<?> packet = entity == null ? null : entity.getUpdatePacket();
            if (packet != null) {
                send(players, packet);
            }
        }
    }

    private void sendLight() {
        var sections = changedLight.iterator();
        while (sections.hasNext()) {
            long key = sections.nextLong();
            SectionPos pos = SectionPos.of(key);
            DataLayer[] current = {layer(LightLayer.SKY, pos), layer(LightLayer.BLOCK, pos)};
            DataLayer[] shown = shownLight.get(key);
            if (current[0] == null && current[1] == null || shown != null && shown[0] == current[0] && shown[1] == current[1]) {
                continue;
            }
            List<ServerPlayer> players = playersKnowing(key);
            if (!players.isEmpty()) {
                shownLight.put(key, current);
                LightMessage message = new LightMessage(pos.x(), pos.y(), pos.z(), LayerBytes.copy(current[0]), LayerBytes.copy(current[1]));
                players.forEach(player -> Network.send(player, message));
            }
        }
        changedLight.clear();
    }

    private List<ServerPlayer> playersKnowing(long section) {
        List<ServerPlayer> players = new ArrayList<>();
        for (PlayerView view : views.values()) {
            if (view.knows(SectionPos.x(section), SectionPos.y(section), SectionPos.z(section))) {
                players.add(view.player());
            }
        }
        return players;
    }

    private static void send(List<ServerPlayer> players, Packet<?> packet) {
        players.forEach(player -> player.connection.send(packet));
    }

    /** The void starts below the lowest cube around, or nowhere when the ground never ends. */
    @Override
    public int voidHeight(int chunkX, int chunkZ) {
        if (generator != null) {
            return -WidePos.LIMIT;
        }
        int lowest = minSection();
        for (int z = -1; z <= 1; z++) {
            for (int x = -1; x <= 1; x++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX + x, chunkZ + z);
                if (chunk != null) {
                    for (int y : CubeColumn.of(chunk).stored()) {
                        lowest = Math.min(lowest, y);
                    }
                }
            }
        }
        return SectionPos.sectionToBlockCoord(lowest);
    }
}
