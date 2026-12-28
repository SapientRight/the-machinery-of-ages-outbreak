package dev.tmoa.outbreak.mob;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.config.InfectedSettings;
import dev.tmoa.outbreak.config.SpecialSettings;
import dev.tmoa.outbreak.survivor.SurvivorState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

/** Weak alone. Its scream sends everything nearby after the player and calls a few more. */
public final class Screamer extends SpecialInfected {
    // Ticks of the action. The model reads them too.
    public static final byte SCREAM = 1;
    public static final int SCREAM_AT = 36, SCREAM_END = 82;
    /** Each alerted mob looks for a path at once, so their number is limited. */
    private static final int MOST_ALERTED = 24;

    public Screamer(EntityType<? extends Screamer> type, Level level) {
        super(type, level, 10);
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ATTACK_DAMAGE, 3);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new ScreamGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
    }

    /** Returns how many zombies came. */
    private int scream(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        playSound(OutbreakMobs.SCREAMER_SCREAM.get(), 4F, 1F);
        int alerted = 0;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(SpecialSettings.ALERT_RADIUS.get()),
                mob -> mob != this && mob.isAlive() && mob.getType().is(OutbreakMod.CARRIERS))) {
            // One scream at a time, however many screamers stand around.
            if (mob instanceof Screamer other) {
                other.cooldown = Math.max(other.cooldown, SpecialSettings.SCREAM_COOLDOWN.get() / 2);
            }
            if (mob.getTarget() == null && alerted < MOST_ALERTED) {
                mob.setTarget(player);
                alerted++;
            }
        }
        SurvivorState state = player.getData(OutbreakMod.SURVIVOR);
        state.panic = Math.min(1F, state.panic + 0.5F);
        int called = 0;
        if (level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            int min = SpecialSettings.CALL_MIN.get();
            int room = InfectedSettings.CAP.get() - state.infectedNearby;
            int size = Math.min(Mth.nextInt(random, min, Math.max(min, SpecialSettings.CALL_MAX.get())), room);
            called = ScreamCall.answer(level, player, size);
            state.infectedNearby += called;
        }
        OutbreakMod.LOGGER.debug("Scream alerted {} and called {}", alerted, called);
        return called;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return OutbreakMobs.SCREAMER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OutbreakMobs.SCREAMER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OutbreakMobs.SCREAMER_DEATH.get();
    }

    /** Draws breath for almost two seconds, which is the time to kill it, and then screams. */
    private final class ScreamGoal extends ActionGoal {
        ScreamGoal() {
            super(Screamer.this, SCREAM, SCREAM_END);
        }

        @Override
        public boolean canUse() {
            return action() == IDLE && cooldown <= 0 && onGround() && getTarget() instanceof ServerPlayer player && player.isAlive()
                    && distanceToSqr(player) < 28 * 28 && getSensing().hasLineOfSight(player);
        }

        @Override
        public void start() {
            super.start();
            playSound(OutbreakMobs.SCREAMER_INHALE.get(), 2F, 1F);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target != null) {
                getLookControl().setLookAt(target, 30F, 30F);
            }
            if (actionTicks() == SCREAM_AT && target instanceof ServerPlayer player) {
                cooldown = SpecialSettings.SCREAM_COOLDOWN.get();
                scream(player);
            }
        }

        @Override
        public void stop() {
            super.stop();
            // Losing sight of the player halfway must not start the wind-up again at once.
            cooldown = Math.max(cooldown, 100);
        }
    }
}
