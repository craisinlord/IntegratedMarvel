package com.craisinlord.integrated_superheroes.hero;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public record SurferBoardPayload(int entityId, int flags, float maxSpeed, float acceleration, float turn, int gearInfo) implements CustomPacketPayload {
    public static final int RIDING = 1;
    public static final int PRECISION = 2;
    public static final int TRAIL = 4;

    public static final Type<SurferBoardPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(IntegratedSuperheroes.MODID, "silver_surfer_board"));
    public static final StreamCodec<ByteBuf, SurferBoardPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SurferBoardPayload::entityId,
            ByteBufCodecs.VAR_INT, SurferBoardPayload::flags,
            ByteBufCodecs.FLOAT, SurferBoardPayload::maxSpeed,
            ByteBufCodecs.FLOAT, SurferBoardPayload::acceleration,
            ByteBufCodecs.FLOAT, SurferBoardPayload::turn,
            ByteBufCodecs.VAR_INT, SurferBoardPayload::gearInfo,
            SurferBoardPayload::new
    );

    private static final Map<Integer, SurferBoardPayload> CLIENT = new ConcurrentHashMap<>();

    static SurferBoardPayload off(int entityId) {
        return new SurferBoardPayload(entityId, 0, 0.0F, 0.0F, 0.0F, 0);
    }

    @Override
    public Type<SurferBoardPayload> type() {
        return TYPE;
    }

    public boolean riding() {
        return (flags & RIDING) != 0;
    }

    public boolean precision() {
        return (flags & PRECISION) != 0;
    }

    public boolean trail() {
        return (flags & TRAIL) != 0;
    }

    public int gear() {
        return gearInfo & 0xFF;
    }

    public int gearCount() {
        return Math.max(1, gearInfo >> 8 & 0xFF);
    }

    static int gearInfo(int gear, int count) {
        return gear & 0xFF | (count & 0xFF) << 8;
    }

    public static SurferBoardPayload client(int entityId) {
        return CLIENT.get(entityId);
    }

    public static Iterable<SurferBoardPayload> clientAll() {
        return CLIENT.values();
    }

    public static void clearClient() {
        CLIENT.clear();
    }

    static void accept(SurferBoardPayload payload) {
        if (payload.riding()) {
            CLIENT.put(payload.entityId(), payload);
        } else {
            CLIENT.remove(payload.entityId());
        }
    }

    public record Gear(int gear) implements CustomPacketPayload {
        public static final Type<Gear> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(IntegratedSuperheroes.MODID, "silver_surfer_gear"));
        public static final StreamCodec<ByteBuf, Gear> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Gear::gear,
                Gear::new
        );

        @Override
        public Type<Gear> type() {
            return TYPE;
        }
    }

    @EventBusSubscriber(modid = IntegratedSuperheroes.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void register(RegisterPayloadHandlersEvent event) {
            event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> accept(payload)));
            event.registrar("1").playToServer(Gear.TYPE, Gear.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    SurferBoardController.selectGear(player, payload.gear());
                }
            }));
        }
    }
}
