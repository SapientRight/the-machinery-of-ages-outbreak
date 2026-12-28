package dev.tmoa.outbreak.command;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.climate.Climate;
import dev.tmoa.outbreak.climate.HeatEffects;
import dev.tmoa.outbreak.horde.HordePlacement;
import dev.tmoa.outbreak.survivor.SurvivorState;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Locale;

/** Operator tools for testing: /outbreak status, infect [ticks], cure, horde, climate [body heat]. */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class OutbreakCommand {
    private OutbreakCommand() {
    }

    /** What a command does to the player who runs it. */
    private interface Action {
        void apply(ServerPlayer player, SurvivorState state);
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("outbreak").requires(source -> source.hasPermission(2))
                .then(Commands.literal("status").executes(c -> status(c.getSource(), (player, state) -> { })))
                .then(Commands.literal("infect").executes(c -> status(c.getSource(), (player, state) -> state.infect()))
                        .then(Commands.argument("ticks", IntegerArgumentType.integer(0)).executes(c -> status(c.getSource(),
                                (player, state) -> state.infectedTicks = IntegerArgumentType.getInteger(c, "ticks")))))
                .then(Commands.literal("cure").executes(c -> status(c.getSource(), (player, state) -> state.cure(0))))
                .then(Commands.literal("horde").executes(c -> status(c.getSource(),
                        (player, state) -> HordePlacement.send(player, state, player.serverLevel()))))
                .then(Commands.literal("climate").executes(c -> climate(c.getSource(), (player, state) -> { }))
                        .then(Commands.argument("heat", FloatArgumentType.floatArg(-1, 1)).executes(c -> climate(c.getSource(),
                                (player, state) -> state.bodyHeat = FloatArgumentType.getFloat(c, "heat"))))));
    }

    private static int status(CommandSourceStack source, Action action) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SurvivorState state = player.getData(OutbreakMod.SURVIVOR);
        action.apply(player, state);
        reply(source, "infected ticks %d, stage %d, immune %d, panic %.2f, endurance %.2f, body heat %.2f, nearby %d, next horde %d",
                state.infectedTicks, state.stage(), state.immuneTicks, state.panic, state.endurance, state.bodyHeat,
                state.infectedNearby, state.nextHorde);
        return 1;
    }

    private static int climate(CommandSourceStack source, Action action) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SurvivorState state = player.getData(OutbreakMod.SURVIVOR);
        action.apply(player, state);
        Climate.Reading now = Climate.read(player, false);
        reply(source, "air %.1f C, felt %.1f C, wet %.2f, fire %.2f, body heat %.3f towards %.2f, stage %d, "
                        + "winter clothing %.0f%%, heat clothing %.0f%%",
                now.air(), now.felt(), now.wet(), now.fire(), state.bodyHeat, now.target(), HeatEffects.stage(state.bodyHeat),
                100 * now.worn().winter(), 100 * now.worn().heat());
        return 1;
    }

    /** English only: this is for operators and for scripts that read it. */
    private static void reply(CommandSourceStack source, String text, Object... values) {
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT, text, values)), false);
    }
}
