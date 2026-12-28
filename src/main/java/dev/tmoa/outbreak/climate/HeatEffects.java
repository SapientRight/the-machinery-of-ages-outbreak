package dev.tmoa.outbreak.climate;

import dev.tmoa.outbreak.survivor.Endurance;

/**
 * What body heat does to a player, by stage: 0 comfortable, 1 mild, 2 moderate, 3 severe, 4 extreme. Free of Minecraft, so
 * that the offline test runs the code of the game.
 */
public final class HeatEffects {
    private static final float[] STAGES = {0.25F, 0.45F, 0.65F, 0.85F};

    private HeatEffects() {
    }

    /** 0 to 4 by how far the body is from comfortable, on either side. */
    public static int stage(float heat) {
        int stage = 0;
        while (stage < 4 && Math.abs(heat) >= STAGES[stage]) {
            stage++;
        }
        return stage;
    }

    /** The stage this mod punishes. 0 while another mod handles that side, so every effect below ends with it. */
    public static int own(float heat, boolean handled) {
        return handled ? 0 : stage(heat);
    }

    /** Endurance drains faster and returns slower by this factor. */
    public static float strain(int stage) {
        return 1F + 0.3F * Math.max(0, stage - 1);
    }

    /** Share of movement speed lost. */
    public static double slow(int stage, boolean cold) {
        if (cold) {
            return stage >= 4 ? 0.25 : stage == 3 ? 0.15 : stage == 2 ? 0.05 : 0;
        }
        return stage >= 4 ? 0.2 : stage == 3 ? 0.1 : 0;
    }

    /** Share of melee damage lost. */
    public static double weak(int stage, boolean cold) {
        return !cold && stage >= 3 ? stage == 4 ? 0.3 : 0.2 : 0;
    }

    /** Share of mining speed lost. */
    public static double mining(int stage, boolean cold) {
        return cold && stage >= 3 ? 0.3 : 0;
    }

    /** Food exhaustion per second. */
    public static float hunger(int stage, boolean cold) {
        return !cold && stage >= 2 ? 0.02F * (stage - 1) : 0;
    }

    /** Multiplies the damage of the config, every four seconds. */
    public static int harm(int stage, float heat) {
        return stage < 4 ? 0 : Math.abs(heat) >= 0.97F ? 2 : 1;
    }

    /** The stage for icon and breath, read from the rounded value the server sends. */
    public static int shown(int tenths, boolean handled) {
        int amount = Math.abs(tenths);
        return handled ? 0 : amount >= 9 ? 4 : amount >= 7 ? 3 : amount >= 5 ? 2 : amount >= 3 ? 1 : 0;
    }
}