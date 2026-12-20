package oas.dreyka.boundlessheights.server;

import net.minecraft.server.players.PlayerList;
import oas.dreyka.boundlessheights.config.Settings;

/**
 * Gives a dedicated server the widths chosen in the settings, and its own ones back when they say 0. In a world played
 * alone the video options of the player decide instead.
 */
final class WidthRules {
    private int normalView;
    private int normalSimulation;
    private int view;
    private int simulation;

    /** Called every tick: the settings may change at any time. */
    void apply(PlayerList players) {
        if (normalView == 0) {
            view = normalView = players.getViewDistance();
            simulation = normalSimulation = players.getSimulationDistance();
        }
        int wantedView = orNormal(Settings.viewWidth(), normalView);
        if (wantedView != view) {
            view = wantedView;
            players.setViewDistance(view);
        }
        int wantedSimulation = orNormal(Settings.simulationWidth(), normalSimulation);
        if (wantedSimulation != simulation) {
            simulation = wantedSimulation;
            players.setSimulationDistance(simulation);
        }
    }

    private static int orNormal(int wanted, int normal) {
        return wanted == 0 ? normal : wanted;
    }
}
