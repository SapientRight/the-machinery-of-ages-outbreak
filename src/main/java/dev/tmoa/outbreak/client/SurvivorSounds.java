package dev.tmoa.outbreak.client;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.climate.Climate;
import dev.tmoa.outbreak.config.ClientSettings;
import dev.tmoa.outbreak.network.OutbreakNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** What only this player hears: the heartbeat of panic, breath in cold and heat, and sounds in the dark. */
@EventBusSubscriber(modid = OutbreakMod.ID, value = Dist.CLIENT)
public final class SurvivorSounds {
    private static final SoundEvent[] DISTANT = {SoundEvents.ZOMBIE_AMBIENT, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR,
            SoundEvents.ZOMBIE_STEP, SoundEvents.GRAVEL_STEP};
    /** Panic from which on the heart is heard, of 20. */
    private static final int LOUD = 8;

    // Ticks until each sound may come again.
    private static int nextBeat, nextSound = 1200, nextBreath = 60;

    private SurvivorSounds() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null || minecraft.isPaused() || player.isCreative() || player.isSpectator()) {
            return;
        }
        heartbeat(player);
        breath(player, level.random);
        if (ClientSettings.DISTANT_SOUNDS.get() && --nextSound <= 0) {
            nextSound = 1800 + level.random.nextInt(4200);
            distant(player, level);
        }
    }

    private static void heartbeat(LocalPlayer player) {
        int panic = OutbreakNetwork.current.panic();
        if (ClientSettings.HEARTBEAT.get() && panic >= LOUD && --nextBeat <= 0) {
            nextBeat = 34 - panic;
            player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 0.25F + panic / 40F, 1.1F);
        }
    }

    /** Quick and shivering in the cold, slow and heavy in the heat. */
    private static void breath(LocalPlayer player, RandomSource random) {
        int heat = OutbreakNetwork.current.heat();
        int stage = ClientSettings.SHOW_TEMPERATURE.get() ? Climate.shown(heat) : 0;
        if (stage < 2) {
            nextBreath = Math.min(nextBreath, 60);
        } else if (--nextBreath <= 0) {
            nextBreath = 1000 - stage * 160 + random.nextInt(300);
            player.playNotifySound(SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, 0.15F + stage * 0.05F, heat < 0 ? 1.6F : 0.75F);
        }
    }

    /** Always behind the player, where there is nothing to see, and only in the dark. */
    private static void distant(LocalPlayer player, ClientLevel level) {
        boolean dark = level.getBrightness(LightLayer.BLOCK, player.blockPosition()) < 8
                && (NightFog.night(level, 1F) > 0.5F || level.getBrightness(LightLayer.SKY, player.blockPosition()) == 0);
        if (!dark || level.dimension() != Level.OVERWORLD) {
            return;
        }
        RandomSource random = level.random;
        double angle = Math.toRadians(player.getYRot() + 180 + random.nextInt(100) - 50);
        level.playLocalSound(player.getX() - Math.sin(angle) * 12, player.getY(), player.getZ() + Math.cos(angle) * 12,
                DISTANT[random.nextInt(DISTANT.length)], SoundSource.AMBIENT, 0.5F, 0.55F + random.nextFloat() * 0.15F, false);
    }
}
