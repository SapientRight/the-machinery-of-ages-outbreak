package dev.tmoa.outbreak.mob;

import dev.tmoa.outbreak.OutbreakMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

/** What the four have in common: one action at a time, seen by the client, and a cooldown that is saved. */
public abstract class SpecialInfected extends Monster {
    public static final byte IDLE = 0;
    private static final EntityDataAccessor<Byte> ACTION = SynchedEntityData.defineId(SpecialInfected.class, EntityDataSerializers.BYTE);

    /** Counted on both sides, so that the model moves in step with the server. */
    private int actionTicks;
    /** Ticks until the next special ability. */
    protected int cooldown;

    protected SpecialInfected(EntityType<? extends SpecialInfected> type, Level level, int experience) {
        super(type, level);
        xpReward = experience;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, SpecialInfected.class, Zombie.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::notices)
                .setUnseenMemoryTicks(200));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, 20, true, false, this::notices));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, 20, true, false, this::notices));
    }

    /** Whether it goes after a target it can see. */
    protected boolean notices(LivingEntity target) {
        return true;
    }

    /** Everything a special ability may hurt. */
    static boolean prey(LivingEntity entity) {
        return entity.isAlive() && !entity.getType().is(OutbreakMod.CARRIERS)
                && !(entity instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, IDLE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) {
            actionTicks = 0;
        }
    }

    /** Starts an action, or ends it with IDLE. */
    public final void act(byte action) {
        entityData.set(ACTION, action);
        actionTicks = 0;
    }

    public final byte action() {
        return entityData.get(ACTION);
    }

    public final int actionTicks() {
        return actionTicks;
    }

    /** Ticks since the action began, or -1 while another one or none is running. */
    public final float since(byte action, float partial) {
        return action() == action ? actionTicks + partial : -1F;
    }

    public final int cooldown() {
        return cooldown;
    }

    @Override
    public void tick() {
        if (action() != IDLE) {
            actionTicks++;
        }
        super.tick();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (cooldown > 0) {
            cooldown--;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Cooldown", cooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        cooldown = tag.getInt("Cooldown");
    }

    /** Holds the body still for one action and clears it afterwards. */
    abstract static class ActionGoal extends Goal {
        private final SpecialInfected mob;
        private final byte action;
        private final int length;

        ActionGoal(SpecialInfected mob, byte action, int length) {
            this.mob = mob;
            this.action = action;
            this.length = length;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canContinueToUse() {
            return mob.isAlive() && mob.action() == action && mob.actionTicks() < length;
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            mob.getNavigation().stop();
            mob.act(action);
        }

        @Override
        public void stop() {
            mob.act(IDLE);
        }
    }
}
