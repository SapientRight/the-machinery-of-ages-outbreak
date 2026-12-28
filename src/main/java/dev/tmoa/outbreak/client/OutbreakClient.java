package dev.tmoa.outbreak.client;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.compat.Compat;
import dev.tmoa.outbreak.compat.VulnusIcon;
import dev.tmoa.outbreak.network.OutbreakNetwork;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Entry point on the client: the settings screen of the Mods menu and the icons. Nothing in this package changes the game. */
@Mod(value = OutbreakMod.ID, dist = Dist.CLIENT)
public final class OutbreakClient {
    public OutbreakClient(IEventBus bus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        bus.addListener(OutbreakClient::layers);
        bus.addListener(OutbreakClient::reloads);
        NeoForge.EVENT_BUS.addListener(OutbreakClient::onLeave);
    }

    private static void layers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(OutbreakMod.id("moodles"), StatusIcons::draw);
        if (Compat.VULNUS) {
            VulnusIcon.register();
        }
    }

    private static void reloads(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> GlowingParts.clear());
    }

    /** The next world must not start with the panic of the last one. */
    private static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        OutbreakNetwork.current = OutbreakNetwork.Status.HEALTHY;
    }
}
