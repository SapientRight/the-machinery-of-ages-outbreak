package dev.tmoa.outbreak.client;

import com.mojang.blaze3d.shaders.FogShape;
import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.config.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Fog that closes in with the night. It can only shorten the view, never lengthen it. */
@EventBusSubscriber(modid = OutbreakMod.ID, value = Dist.CLIENT)
public final class NightFog {
    private NightFog() {
    }

    /** 0 by day, 1 on the darkest night. */
    static float night(ClientLevel level, float partial) {
        return Mth.clamp((1F - level.getSkyDarken(partial)) / 0.8F, 0F, 1F);
    }

    /** Water, lava and powder snow keep the fog of the game. */
    @SubscribeEvent
    static void onFog(ViewportEvent.RenderFog event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !ClientSettings.NIGHT_FOG.get() || level.dimension() != Level.OVERWORLD
                || event.getType() != FogType.NONE || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }
        float night = night(level, (float) event.getPartialTick());
        if (night <= 0.01F) {
            return;
        }
        float day = event.getFarPlaneDistance();
        float far = Mth.lerp(night, day, Math.min(day, ClientSettings.NIGHT_FOG_DISTANCE.get()));
        event.setFarPlaneDistance(far);
        event.setNearPlaneDistance(Mth.lerp(night, event.getNearPlaneDistance(), far * 0.15F));
        event.setFogShape(FogShape.SPHERE);
        // The event only takes the new distances when it is cancelled.
        event.setCanceled(true);
    }
}
