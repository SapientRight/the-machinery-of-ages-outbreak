package dev.tmoa.outbreak;

import dev.tmoa.health.rules.Tuning;
import dev.tmoa.outbreak.climate.HeatEffects;
import dev.tmoa.outbreak.compat.VulnusBridge;

/**
 * Offline test of who punishes cold and heat. It switches the real settings of Vulnus while running and asks through the
 * real bridge, in both directions, for the server effects and for icon and breath.
 */
public final class HandoverTest {
    private static int failed, checked;

    public static void main(String[] args) {
        // On, off and on again, so that a stored answer would be noticed.
        for (boolean cold : new boolean[]{true, false, true}) {
            for (boolean heat : new boolean[]{true, false, true}) {
                Tuning.active.hypothermia = cold;
                Tuning.active.heatIllness = heat;
                need(VulnusBridge.handles(true) == cold && VulnusBridge.handles(false) == heat, "the bridge does not follow the settings");
                for (int tenths = -10; tenths <= 10; tenths++) {
                    side(tenths, VulnusBridge.handles(tenths < 0));
                }
            }
        }
        // Without Vulnus nothing is handled: the numbers of 1.6.0.
        double[][] old = {
                // heat, strain, slow, weak, mining, hunger, harm, shown
                {-1, 1.9, 0.25, 0, 0.3, 0, 2, 4}, {-0.9, 1.9, 0.25, 0, 0.3, 0, 1, 4}, {-0.7, 1.6, 0.15, 0, 0.3, 0, 0, 3},
                        {-0.5, 1.3, 0.05, 0, 0, 0, 0, 2},
                {-0.3, 1, 0, 0, 0, 0, 0, 1}, {0, 1, 0, 0, 0, 0, 0, 0}, {0.3, 1, 0, 0, 0, 0, 0, 1}, {0.5, 1.3, 0, 0, 0, 0.02, 0, 2},
                {0.7, 1.6, 0.1, 0.2, 0, 0.04, 0, 3}, {0.9, 1.9, 0.2, 0.3, 0, 0.06, 1, 4}, {1, 1.9, 0.2, 0.3, 0, 0.06, 2, 4}};
        for (double[] row : old) {
            double[] now = all((float) row[0], false);
            for (int i = 0; i < now.length; i++) {
                need(Math.abs(now[i] - row[i + 1]) < 1e-6, "heat " + row[0] + ", number " + i + ": " + now[i] + " instead of "
                        + row[i + 1]);
            }
        }
        System.out.println(failed == 0 ? "hand-over test passed: " + checked + " checks" : "hand-over test FAILED");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void side(int tenths, boolean handled) {
        double[] now = all(tenths / 10F, handled), plain = all(tenths / 10F, false), none = {1, 0, 0, 0, 0, 0, 0};
        for (int i = 0; i < now.length; i++) {
            need(now[i] == (handled ? none[i] : plain[i]), "heat " + tenths + ", handled " + handled + ", number " + i + ": " + now[i]);
        }
    }

    /** Strain, slowness, weak blows, mining, hunger, harm, and the stage of icon and breath. */
    private static double[] all(float heat, boolean handled) {
        int stage = HeatEffects.own(heat, handled);
        boolean cold = heat < 0;
        return new double[]{HeatEffects.strain(stage), HeatEffects.slow(stage, cold), HeatEffects.weak(stage, cold),
                HeatEffects.mining(stage, cold),
                HeatEffects.hunger(stage, cold), HeatEffects.harm(stage, heat), HeatEffects.shown(Math.round(heat * 10), handled)};
    }

    private static void need(boolean good, String text) {
        checked++;
        if (!good) {
            failed++;
            System.out.println("ERROR: " + text);
        }
    }
}