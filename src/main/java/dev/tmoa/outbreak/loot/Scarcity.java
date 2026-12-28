package dev.tmoa.outbreak.loot;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.tmoa.outbreak.OutbreakMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

import java.io.Reader;
import java.util.List;

/**
 * How little is left to find. The rules live in data/tmoa_outbreak/scarcity.json and cover three things: loot rolled for
 * searchable containers, items saved inside structure files, and valuable blocks those structures are built from. Without
 * the file nothing changes.
 */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class Scarcity {
    private static final ResourceLocation FILE = OutbreakMod.id("scarcity.json");
    /** Null without rules. */
    private static volatile ScarcityRules current;

    private Scarcity() {
    }

    static ScarcityRules rules() {
        return current;
    }

    @SubscribeEvent
    static void onReload(AddReloadListenerEvent event) {
        event.addListener((ResourceManagerReloadListener) Scarcity::load);
    }

    /** A broken file changes no loot at all, rather than some of it. */
    private static void load(ResourceManager resources) {
        ScarcityRules loaded = null;
        var file = resources.getResource(FILE);
        if (file.isPresent()) {
            try (Reader reader = file.get().openAsReader()) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                loaded = new ScarcityRules(ScarcityRules.Data.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
                OutbreakMod.LOGGER.info("Scarcity: {} item rules, {} replaced blocks", loaded.itemRules(), loaded.replacedBlocks());
            } catch (Exception e) {
                OutbreakMod.LOGGER.error("Scarcity: could not read {}, loot stays as it was", FILE, e);
            }
        }
        current = loaded;
    }

    /** Thins the rolled loot of one table in place. */
    static void thinLoot(ResourceLocation table, List<ItemStack> loot, RandomSource random) {
        ScarcityRules rules = current;
        if (rules == null || !rules.covers(table)) {
            return;
        }
        loot.replaceAll(stack -> rules.thin(stack, random));
        loot.removeIf(ItemStack::isEmpty);
    }
}
