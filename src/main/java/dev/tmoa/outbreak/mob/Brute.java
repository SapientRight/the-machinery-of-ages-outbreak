package dev.tmoa.outbreak.mob;

import dev.tmoa.outbreak.config.SpecialSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** A slow mountain of flesh. Every attack is announced: a raised arm, both arms overhead, or a lowered shoulder. */
public final class Brute extends SpecialInfected {
    // Actions, and the ticks at which each one hits, locks its direction and ends. The model reads them too.
    public static final byte BLOW = 1, SLAM = 2, CHARGE = 3, STAGGER = 4;
    public static final int BLOW_HIT = 9, BLOW_END = 18, SLAM_HIT = 32, SLAM_END = 48;
    public static final int CHARGE_LOCK = 18, CHARGE_GO = 26, CHARGE_END = 54, STAGGER_END = 45;
    private static final double SLAM_RADIUS = 4.5, BLOW_DAMAGE = 7, SLAM_DAMAGE = 9, CHARGE_DAMAGE = 8;

    /** Tick of life from which on it may strike again. */
    private int nextBlow;

    public Brute(EntityType<? extends Brute> type, Level level) {
        super(type, level, 25);
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 120).add(Attributes.MOVEMENT_SPEED, 0.16)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ATTACK_DAMAGE, BLOW_DAMAGE).add(Attributes.ATTACK_KNOCKBACK, 2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.95).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new SlamGoal());
        goalSelector.addGoal(1, new ChargeGoal());
        goalSelector.addGoal(1, new StaggerGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false) {
            /** Only raises the arm. The hit itself comes in {@link #customServerAiStep}, so there is time to step back. */
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (action() == IDLE && tickCount >= nextBlow && isWithinMeleeAttackRange(target) && getSensing().hasLineOfSight(target)) {
                    nextBlow = tickCount + 40;
                    act(BLOW);
                    playSound(OutbreakMobs.BRUTE_SWING.get(), 1F, 1F);
                }
            }
        });
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (action() != BLOW) {
            return;
        }
        if (actionTicks() == BLOW_HIT) {
            LivingEntity target = getTarget();
            if (target != null && target.isAlive() && isWithinMeleeAttackRange(target) && getSensing().hasLineOfSight(target)) {
                doHurtTarget(target);
            }
        } else if (actionTicks() >= BLOW_END) {
            act(IDLE);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BLOW_DAMAGE * SpecialSettings.BRUTE_STRENGTH.get());
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            fling(target, 0, 0, 0.42);
        }
        return hit;
    }

    /** The hit has already pushed a little; the height is a limit, so nobody dies of the fall. */
    private static void fling(Entity target, double x, double z, double up) {
        Vec3 now = target.getDeltaMovement();
        target.setDeltaMovement(now.x + x, Math.max(now.y, up), now.z + z);
        target.hurtMarked = true;
    }

    /** Everybody an ability can hurt within this distance of the body. */
    private List<LivingEntity> near(double wide, double high) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(wide, high, wide), SpecialInfected::prey);
    }

    /** Hurts one victim of an ability and throws it away from the brute. A raised shield takes the damage and most of the push. */
    private void smash(LivingEntity victim, double damage, double push, double up) {
        boolean hit = victim.hurt(damageSources().mobAttack(this), (float) (damage * SpecialSettings.BRUTE_STRENGTH.get()));
        Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1).normalize().scale(hit ? push : push * 0.4);
        fling(victim, away.x, away.z, hit ? up : up * 0.4);
    }

    /** A ring of the ground it stands on. */
    private void dust(double radius, int points) {
        BlockPos below = getOnPos();
        BlockState ground = level().getBlockState(below);
        if (ground.getRenderShape() == RenderShape.INVISIBLE || !(level() instanceof ServerLevel level)) {
            return;
        }
        for (int i = 0; i < points; i++) {
            float angle = (i + random.nextFloat()) / points * Mth.TWO_PI;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX() + Mth.cos(angle) * radius, getY() + 0.1,
                    getZ() + Mth.sin(angle) * radius, 2, 0.15, 0.05, 0.15, 0.1);
        }
    }

    /** Turns the whole body at once, which a charge needs. */
    private void face(Vec3 way) {
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90F;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return OutbreakMobs.BRUTE_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OutbreakMobs.BRUTE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OutbreakMobs.BRUTE_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        playSound(OutbreakMobs.BRUTE_STEP.get(), 0.5F, 1F);
    }

    /** Arms overhead for a second and a half, a ring of dust where it will land, then everything on the ground inside is thrown. */
    private final class SlamGoal extends ActionGoal {
        SlamGoal() {
            super(Brute.this, SLAM, SLAM_END);
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return action() == IDLE && cooldown <= 0 && target != null && target.isAlive() && onGround() && distanceToSqr(target) < 16
                    && Math.abs(target.getY() - getY()) < 1.5 && getSensing().hasLineOfSight(target);
        }

        @Override
        public void start() {
            super.start();
            cooldown = 160;
            playSound(OutbreakMobs.BRUTE_ROAR.get(), 1.5F, 1F);
        }

        @Override
        public void tick() {
            int t = actionTicks();
            if (t < SLAM_HIT) {
                if (getTarget() != null && t < SLAM_HIT - 8) {
                    getLookControl().setLookAt(getTarget(), 10F, 10F);
                }
                if (t % 4 == 0) {
                    dust(SLAM_RADIUS, 16);
                }
            } else if (t == SLAM_HIT) {
                playSound(OutbreakMobs.BRUTE_SLAM.get(), 2F, 1F);
                for (double r = 1.5; r <= SLAM_RADIUS; r += 1) {
                    dust(r, (int) (r * 10));
                }
                for (LivingEntity victim : near(SLAM_RADIUS, 1)) {
                    double distance = Math.sqrt(Mth.square(victim.getX() - getX()) + Mth.square(victim.getZ() - getZ()));
                    // A jump at the right moment or a step out of the ring saves the victim.
                    if (distance <= SLAM_RADIUS && victim.getY() < getY() + 0.8 && hasLineOfSight(victim)) {
                        smash(victim, SLAM_DAMAGE - distance, 0.9, 0.5);
                    }
                }
            }
        }
    }

    /** Lowers the shoulder for over a second and then runs in a straight line. Hitting a wall stuns it. */
    private final class ChargeGoal extends ActionGoal {
        private Vec3 way = Vec3.ZERO;
        private boolean done;

        ChargeGoal() {
            super(Brute.this, CHARGE, CHARGE_END);
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (action() != IDLE || cooldown > 0 || target == null || !target.isAlive() || !onGround() || random.nextInt(8) != 0) {
                return false;
            }
            double distance = distanceToSqr(target);
            return distance > 36 && distance < 196 && Math.abs(target.getY() - getY()) < 1.5 && getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return !done && super.canContinueToUse();
        }

        @Override
        public void start() {
            super.start();
            done = false;
            cooldown = 260;
            playSound(OutbreakMobs.BRUTE_ROAR.get(), 2F, 1.15F);
        }

        @Override
        public void stop() {
            // Running into a wall has already begun the next action.
            if (action() == CHARGE) {
                super.stop();
            }
        }

        @Override
        public void tick() {
            int t = actionTicks();
            LivingEntity target = getTarget();
            if (t < CHARGE_LOCK && target != null) {
                way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            }
            if (way.lengthSqr() < 0.5) {
                way = getLookAngle().multiply(1, 0, 1).normalize();
            }
            face(way);
            if (t < CHARGE_GO) {
                if (t % 6 == 0) {
                    dust(0.8, 5);
                }
                return;
            }
            if (t > CHARGE_GO + 2 && horizontalCollision) {
                act(STAGGER);
                playSound(OutbreakMobs.BRUTE_SLAM.get(), 1.5F, 1.2F);
                return;
            }
            // Not over a cliff.
            if (onGround() && level().noCollision(Brute.this, getBoundingBox().move(way.scale(1.2)).expandTowards(0, -4, 0))) {
                done = true;
                return;
            }
            setDeltaMovement(way.x * 0.42, getDeltaMovement().y, way.z * 0.42);
            if (t % 4 == 0) {
                playSound(OutbreakMobs.BRUTE_STEP.get(), 1F, 0.9F);
                dust(0.6, 4);
            }
            for (LivingEntity victim : near(0.4, 0)) {
                smash(victim, CHARGE_DAMAGE, 1.3, 0.45);
                playSound(OutbreakMobs.BRUTE_SWING.get(), 1F, 0.8F);
                done = true;
            }
        }
    }

    /** Stands stunned after it ran into a wall: the best moment to attack it. */
    private final class StaggerGoal extends ActionGoal {
        StaggerGoal() {
            super(Brute.this, STAGGER, STAGGER_END);
        }

        @Override
        public boolean canUse() {
            return action() == STAGGER;
        }
    }
}
