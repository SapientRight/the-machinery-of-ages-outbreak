package dev.tmoa.outbreak.mob;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.config.SpecialSettings;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Bursts when it dies. Badly hurt it swells for two and a half seconds and then bursts on its own, so there is time to back off. */
public final class Bloater extends SpecialInfected {
    // Actions and their times in ticks. The model reads them too.
    public static final byte SWELL = 1;
    public static final int SWELL_END = 50;
    /** Share of health below which it swells. */
    private static final float SWELL_BELOW = 0.3F;
    private static final double INFECTION_RADIUS = 4;

    /** Whoever hurt it last gets the kill, even when it bursts on its own. */
    private UUID lastPlayer;
    private boolean burst;

    public Bloater(EntityType<? extends Bloater> type, Level level) {
        super(type, level, 12);
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 90).add(Attributes.MOVEMENT_SPEED, 0.15)
                .add(Attributes.FOLLOW_RANGE, 28).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new SwellGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer player) {
            lastPlayer = player.getUUID();
        }
        return hurt;
    }

    /** Dies through the last player who hurt it, or through nobody. */
    private void burstAlone() {
        Player player = lastPlayer == null ? null : level().getPlayerByUUID(lastPlayer);
        DamageSource source = new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.GENERIC_KILL), null, player);
        hurt(source, Float.MAX_VALUE);
        if (isAlive()) {
            setHealth(0);
            die(source);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        // A cancelled death leaves it alive.
        if (!burst && isDeadOrDying() && level() instanceof ServerLevel level) {
            burst = true;
            burst(level);
            // The body is gone with the burst instead of falling over.
            deathTime = 18;
        }
    }

    /** The cloud harms everybody in it. The infection takes one roll at the moment of the burst. */
    private void burst(ServerLevel level) {
        playSound(OutbreakMobs.BLOATER_BURST.get(), 2F, 1F);
        level.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY() + 1, getZ(), 70, 0.5, 0.6, 0.5, 0.35);
        level.sendParticles(ParticleTypes.SNEEZE, getX(), getY() + 1, getZ(), 90, 0.7, 0.6, 0.7, 0.18);
        AreaEffectCloud cloud = new AreaEffectCloud(level, getX(), getY(), getZ());
        cloud.setPotionContents(new PotionContents(Optional.empty(), Optional.of(0x8A9632),
                List.of(new MobEffectInstance(MobEffects.POISON, 80), new MobEffectInstance(MobEffects.CONFUSION, 120))));
        cloud.setRadius(4F);
        cloud.setWaitTime(10);
        cloud.setDuration(140);
        cloud.setRadiusPerTick(-2.5F / 140);
        level.addFreshEntity(cloud);
        for (ServerPlayer player : level.players()) {
            if (prey(player) && distanceToSqr(player) < INFECTION_RADIUS * INFECTION_RADIUS && hasLineOfSight(player)
                    && random.nextDouble() < SpecialSettings.BURST_INFECTION.get()) {
                player.getData(OutbreakMod.SURVIVOR).infect();
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (lastPlayer != null) {
            tag.putUUID("LastPlayer", lastPlayer);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lastPlayer = tag.hasUUID("LastPlayer") ? tag.getUUID("LastPlayer") : null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return OutbreakMobs.BLOATER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OutbreakMobs.BLOATER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OutbreakMobs.BLOATER_DEATH.get();
    }

    /** Stands still and grows until it bursts. Killing it in time bursts it earlier, not less. */
    private final class SwellGoal extends ActionGoal {
        SwellGoal() {
            super(Bloater.this, SWELL, SWELL_END + 1);
        }

        @Override
        public boolean canUse() {
            return isAlive() && getHealth() <= getMaxHealth() * SWELL_BELOW;
        }

        @Override
        public void start() {
            super.start();
            playSound(OutbreakMobs.BLOATER_SWELL.get(), 2F, 1F);
        }

        @Override
        public void tick() {
            if (actionTicks() >= SWELL_END) {
                burstAlone();
            } else if (actionTicks() % 5 == 0 && level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.SNEEZE, getX(), getY() + 1.1, getZ(), 6, 0.5, 0.4, 0.5, 0.05);
            }
        }
    }
}
