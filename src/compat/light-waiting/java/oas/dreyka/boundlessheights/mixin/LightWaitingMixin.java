package oas.dreyka.boundlessheights.mixin;

import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.objects.ObjectList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ChunkTaskPriorityQueueSorter;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.util.thread.ProcessorHandle;
import net.minecraft.world.level.ChunkPos;
import oas.dreyka.boundlessheights.light.LightWaiting;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Later versions can wait for the light of a chunk; this one cannot, so the same is added here. */
@Mixin(ThreadedLevelLightEngine.class)
public abstract class LightWaitingMixin implements LightWaiting {
    @Shadow
    @Final
    private ObjectList<Pair<?, Runnable>> lightTasks;
    @Shadow
    @Final
    private ProcessorHandle<ChunkTaskPriorityQueueSorter.Message<Runnable>> sorterMailbox;

    /** Light thread only. */
    @Unique
    private final List<Runnable> boundlessheights$waiting = new ArrayList<>();

    /** Asked with the lowest priority, so it comes after everything already planned for the chunk. */
    @Override
    public void boundlessheights$afterWork(ChunkPos chunk, Runnable action) {
        sorterMailbox.tell(ChunkTaskPriorityQueueSorter.message(() -> {
            if (lightTasks.isEmpty()) {
                action.run();
            } else {
                boundlessheights$waiting.add(action);
            }
        }, chunk.toLong(), () -> ChunkLevel.MAX_LEVEL));
    }

    @Inject(method = "runUpdate", at = @At("TAIL"))
    private void boundlessheights$workDone(CallbackInfo info) {
        if (lightTasks.isEmpty() && !boundlessheights$waiting.isEmpty()) {
            boundlessheights$waiting.forEach(Runnable::run);
            boundlessheights$waiting.clear();
        }
    }
}
