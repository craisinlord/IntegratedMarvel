package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record SuitNukePayload(int ticks, int total) implements CustomPacketPayload {
    public static final SuitNukePayload NONE = new SuitNukePayload(0, 0);
    public static final Type<SuitNukePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(IntegratedSuperheroes.MODID, "suit_nuke"));
    public static final StreamCodec<ByteBuf, SuitNukePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SuitNukePayload::ticks,
            ByteBufCodecs.VAR_INT, SuitNukePayload::total,
            SuitNukePayload::new
    );
    private static volatile SuitNukePayload current = NONE;
    private static volatile long receivedAt;

    @Override
    public Type<SuitNukePayload> type() {
        return TYPE;
    }

    static SuitNukePayload current() {
        return current;
    }

    static long receivedAt() {
        return receivedAt;
    }

    static void accept(SuitNukePayload payload) {
        current = payload;
        receivedAt = System.currentTimeMillis();
    }

    @EventBusSubscriber(modid = IntegratedSuperheroes.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void register(RegisterPayloadHandlersEvent event) {
            event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> accept(payload)));
        }
    }
}
