package dev.tmoa.outbreak.survivor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.tmoa.outbreak.config.InfectionSettings;
import dev.tmoa.outbreak.network.OutbreakNetwork;

/** Everything the mod remembers about one player's current life. The names in the codec are in saved worlds and must stay. */
public final class SurvivorState {
    public static final Codec<SurvivorState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("infected_ticks", -1).forGetter(s -> s.infectedTicks),
            Codec.FLOAT.optionalFieldOf("endurance", 1F).forGetter(s -> s.endurance),
            Codec.LONG.optionalFieldOf("next_horde", 0L).forGetter(s -> s.nextHorde),
            Codec.INT.optionalFieldOf("immune_ticks", 0).forGetter(s -> s.immuneTicks),
            Codec.FLOAT.optionalFieldOf("body_heat", 0F).forGetter(s -> s.bodyHeat)
    ).apply(i, SurvivorState::new));

    /** Ticks since infection, or -1 when healthy. */
    public int infectedTicks = -1;
    /** 1 rested, 0 exhausted. */
    public float endurance = 1F;
    /** Game time of the next horde, or 0 before the first one is planned. */
    public long nextHorde;
    /** Ticks of play left in which no wound can infect. */
    public int immuneTicks;
    /** -1 freezing to death, 0 comfortable, 1 dying of heat. */
    public float bodyHeat;

    // Rebuilt while playing, never saved.
    /** 0 calm, 1 full panic. */
    public float panic;
    public int infectedNearby;
    public double lastX, lastZ;
    /** What the client knows, or null when it knows nothing yet. */
    public OutbreakNetwork.Status sent;

    public SurvivorState() {
    }

    private SurvivorState(int infectedTicks, float endurance, long nextHorde, int immuneTicks, float bodyHeat) {
        this.infectedTicks = infectedTicks;
        this.endurance = endurance;
        this.nextHorde = nextHorde;
        this.immuneTicks = immuneTicks;
        this.bodyHeat = bodyHeat;
    }

    public boolean infected() {
        return infectedTicks >= 0;
    }

    /** Does nothing to somebody who is infected or protected already. */
    public void infect() {
        if (!infected() && immuneTicks <= 0) {
            infectedTicks = 0;
        }
    }

    /** Ends the infection and keeps new ones out for a while. */
    public void cure(int immunity) {
        infectedTicks = -1;
        immuneTicks = Math.max(immuneTicks, immunity);
    }

    /** 0 hidden, 1 anxious, 2 queasy, 3 nauseous, 4 feverish. */
    public int stage() {
        if (!infected()) {
            return 0;
        }
        float progress = (float) infectedTicks / InfectionSettings.FATAL_TICKS.get();
        // The last third is the worst, which leaves time for a trip to find a cure.
        return progress < 0.06F ? 0 : progress < 0.18F ? 1 : progress < 0.35F ? 2 : progress < 0.68F ? 3 : 4;
    }
}
