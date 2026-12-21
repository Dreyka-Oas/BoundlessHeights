package oas.dreyka.boundlessheights.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import oas.dreyka.boundlessheights.config.Settings;

/**
 * In a world of their own, players change the widths from the settings of the mod as well as from the video options:
 * both move the same slider, and the last change wins.
 */
public final class WidthOptions {
    private static final long LARGE_MEMORY = 1_000_000_000;
    private static final int LOW_MEMORY_WIDEST_VIEW = 16;

    private static int view;
    private static int simulation;

    private WidthOptions() {
    }

    /** Called every tick of the world on screen. */
    public static void apply() {
        Minecraft game = Minecraft.getInstance();
        if (game.getSingleplayerServer() == null) {
            return;
        }
        int wantedView = Settings.viewWidth();
        int wantedSimulation = Settings.simulationWidth();
        if (wantedView == view && wantedSimulation == simulation) {
            return;
        }
        if (wantedView != view) {
            move(game.options.renderDistance(), wantedView);
        }
        if (wantedSimulation != simulation) {
            move(game.options.simulationDistance(), wantedSimulation);
        }
        view = wantedView;
        simulation = wantedSimulation;
        game.options.save();
    }

    /** The sliders themselves stop earlier when the game was given little memory, and refuse anything past their end. */
    private static void move(OptionInstance<Integer> slider, int width) {
        if (width != 0) {
            slider.set(Math.min(width, Runtime.getRuntime().maxMemory() >= LARGE_MEMORY ? Settings.WIDEST_VIEW : LOW_MEMORY_WIDEST_VIEW));
        }
    }
}
