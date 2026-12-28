package dev.tmoa.outbreak.network;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.survivor.SurvivorState;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The one message of this mod: the server tells a player their own status, but only when it changes. */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class OutbreakNetwork {
    /** Last status the client was told. Lives here so that common code never loads client classes. */
    public static volatile Status current = Status.HEALTHY;

    private OutbreakNetwork() {
    }

    /** Panic and endurance run from 0 to 20 and heat from -10 to 10, which keeps packets rare. */
    public record Status(int stage, int panic, int endurance, int heat) implements CustomPacketPayload {
        /** Before the first message, and between two worlds. */
        public static final Status HEALTHY = new Status(0, 0, 20, 0);
        public static final Type<Status> TYPE = new Type<>(OutbreakMod.id("status"));
        public static final StreamCodec<ByteBuf, Status> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Status::stage, ByteBufCodecs.VAR_INT, Status::panic,
                ByteBufCodecs.VAR_INT, Status::endurance, ByteBufCodecs.VAR_INT, Status::heat, Status::new);

        @Override
        public Type<Status> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        // Raise the number whenever the message changes, so that old clients are turned away.
        event.registrar("2").playToClient(Status.TYPE, Status.CODEC, (status, context) -> current = status);
    }

    /** Sends the status of a player if it differs from what the client was told last. */
    public static void sync(ServerPlayer player, SurvivorState state) {
        Status status = new Status(state.stage(), Math.round(state.panic * 20), Math.round(state.endurance * 20),
                Math.round(state.bodyHeat * 10));
        if (!status.equals(state.sent)) {
            state.sent = status;
            PacketDistributor.sendToPlayer(player, status);
        }
    }
}
