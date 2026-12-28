package dev.tmoa.outbreak.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Follows in silence at the edge of sight, backs off when it is looked at, and jumps when it is not. */
public final class Stalker extends SpecialInfected {
    public static final byte CROUCH = 1, LEAP = 2;
    public static final int CROUCH_END = 16, LEAP_END = 24;

    /** Circles out of reach, runs from a look or a shot, or attacks. */
    enum Mood { LURK, RETREAT, RUSH }

    private Mood mood = Mood.LURK;
    private int moodTicks;
    /** Ticks out of the player's sight until it dares to attack. */
    private int nerve = 160;
    /** Times a look has turned it away since the last attack. */
    private int retreats;

    public Stalker(EntityType<? extends Stalker> type, Level level) {
        super(type, level, 12);
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.FOLLOW_RANGE, 40).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.STEP_HEIGHT, 1)
                .add(Attributes.SAFE_FALL_DISTANCE, 8);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new PounceGoal());
        goalSelector.addGoal(2, new StalkGoal());
    }

    /** By day and in the open it only defends its own few steps. */
    private boolean awake() {
        return !level().isDay() || level().getMaxLocalRawBrightness(blockPosition()) < 8;
    }

    @Override
    protected boolean notices(LivingEntity target) {
        return awake() || distanceToSqr(target) < 100;
    }

    private void mood(Mood next) {
        mood = next;
        moodTicks = 0;
        if (next == Mood.LURK) {
            nerve = 80 + random.nextInt(120);
        }
    }

    /** For tests and the log. */
    public String moodName() {
        return mood.name();
    }

    /** Whether it is near the middle of the view and nothing hides it. */
    private boolean watchedBy(LivingEntity target) {
        Vec3 way = getEyePosition().subtract(target.getEyePosition()).normalize();
        return target.getViewVector(1F).dot(way) > 0.965 && target.hasLineOfSight(this);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive() && source.getEntity() instanceof LivingEntity attacker && mood != Mood.RETREAT) {
            // Shot from afar it hides, cornered up close it fights.
            mood(distanceToSqr(attacker) > 144 ? Mood.RETREAT : Mood.RUSH);
        }
        return hurt;
    }

    /** Silent on purpose, in voice and steps. */
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OutbreakMobs.STALKER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OutbreakMobs.STALKER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
    }

    /** Everything between two leaps, by mood. */
    private final class StalkGoal extends Goal {
        private int nextPath, nextBite, bites, side = 1;
        private boolean watched;

        StalkGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            side = random.nextBoolean() ? 1 : -1;
            nextPath = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
            if (getTarget() == null) {
                mood(Mood.LURK);
            }
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            double distance = distanceTo(target);
            moodTicks++;
            if (tickCount % 4 == 0) {
                watched = watchedBy(target);
                if (!awake() && distance > 14) {
                    setTarget(null);
                    return;
                }
            }
            getLookControl().setLookAt(target, 30F, 30F);
            switch (mood) {
                case LURK -> lurk(target, distance);
                case RETREAT -> retreat(target, distance);
                case RUSH -> rush(target, distance);
            }
        }

        private void lurk(LivingEntity target, double distance) {
            if (distance < 7) {
                mood(Mood.RUSH);
            } else if (watched && distance > 10) {
                // Far enough out it just stares back.
                if (distance < 25) {
                    mood(Mood.RETREAT);
                } else {
                    getNavigation().stop();
                }
            } else if (!watched && --nerve <= 0) {
                retreats = 0;
                mood(Mood.RUSH);
            } else if (tickCount >= nextPath) {
                nextPath = tickCount + 20 + random.nextInt(20);
                if (distance > 24) {
                    getNavigation().moveTo(target, 1.0);
                } else {
                    // Circle at about 17 blocks.
                    Vec3 out = position().subtract(target.position()).multiply(1, 0, 1).normalize().yRot(side * 0.6F).scale(17);
                    if (!getNavigation().moveTo(target.getX() + out.x, target.getY(), target.getZ() + out.z, 0.9)) {
                        side = -side;
                    }
                }
            }
        }

        private void retreat(LivingEntity target, double distance) {
            if (moodTicks > 160 || distance > 28 || moodTicks > 30 && !target.hasLineOfSight(Stalker.this)) {
                mood(Mood.LURK);
            } else if (moodTicks > 40 && distance < 5) {
                mood(Mood.RUSH);
            } else if (getNavigation().isDone() || moodTicks == 1) {
                Vec3 away = DefaultRandomPos.getPosAway(Stalker.this, 16, 7, target.position());
                if (away != null) {
                    getNavigation().moveTo(away.x, away.y, away.z, 1.8);
                }
            }
        }

        private void rush(LivingEntity target, double distance) {
            if (watched && distance > 12 && retreats < 2 && moodTicks > 10) {
                // It gives in twice, then it comes anyway.
                retreats++;
                mood(Mood.RETREAT);
                return;
            }
            if (moodTicks > 400) {
                mood(Mood.LURK);
                return;
            }
            if (tickCount >= nextPath) {
                nextPath = tickCount + 6;
                getNavigation().moveTo(target, 1.8);
            }
            if (tickCount >= nextBite && isWithinMeleeAttackRange(target) && getSensing().hasLineOfSight(target)) {
                nextBite = tickCount + 25;
                swing(InteractionHand.MAIN_HAND);
                // A few bites and it is gone again.
                if (doHurtTarget(target) && ++bites >= 2) {
                    bites = 0;
                    retreats = 0;
                    mood(Mood.RETREAT);
                }
            }
        }
    }

    /** Presses itself to the ground with a hiss, then jumps at where the target stood. */
    private final class PounceGoal extends ActionGoal {
        private Vec3 aim;

        PounceGoal() {
            super(Stalker.this, CROUCH, CROUCH_END + 1);
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (mood != Mood.RUSH || cooldown > 0 || action() != IDLE || target == null || !target.isAlive() || !onGround()) {
                return false;
            }
            double distance = distanceToSqr(target);
            return distance > 6 && distance < 49 && getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            if (action() != LEAP) {
                return super.canContinueToUse();
            }
            return isAlive() && actionTicks() < LEAP_END && (actionTicks() < 4 || !onGround());
        }

        @Override
        public void start() {
            super.start();
            aim = getTarget() == null ? position() : getTarget().position();
            playSound(OutbreakMobs.STALKER_HISS.get(), 1F, 1F);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (action() == CROUCH) {
                if (target != null) {
                    getLookControl().setLookAt(target, 40F, 40F);
                    if (actionTicks() < CROUCH_END - 4) {
                        aim = target.position();
                    }
                }
                if (actionTicks() >= CROUCH_END) {
                    Vec3 way = aim.subtract(position());
                    double flat = way.horizontalDistance();
                    Vec3 jump = way.multiply(1, 0, 1).normalize().scale(Mth.clamp(flat / 4.4, 0.4, 1.5));
                    setDeltaMovement(jump.x, 0.38 + Mth.clamp(way.y * 0.1, 0, 0.25), jump.z);
                    hasImpulse = true;
                    float yaw = (float) (Mth.atan2(jump.z, jump.x) * Mth.RAD_TO_DEG) - 90F;
                    setYRot(yaw);
                    yBodyRot = yaw;
                    act(LEAP);
                    playSound(OutbreakMobs.STALKER_LEAP.get(), 1F, 1F);
                }
            } else if (target != null && target.isAlive() && getBoundingBox().inflate(0.35).intersects(target.getBoundingBox())) {
                doHurtTarget(target);
                setDeltaMovement(getDeltaMovement().multiply(-0.3, 1, -0.3));
                retreats = 0;
                mood(Mood.RETREAT);
                act(IDLE);
            }
        }

        @Override
        public void stop() {
            super.stop();
            cooldown = 90;
        }
    }
}
