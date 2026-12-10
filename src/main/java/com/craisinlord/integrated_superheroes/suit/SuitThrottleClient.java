package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.craisinlord.integrated_superheroes.compat.FlightClientConfig;
import com.craisinlord.integrated_superheroes.hero.IronManSuits;
import com.craisinlord.integrated_superheroes.hero.SurferBoardClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = IntegratedSuperheroes.MODID, value = Dist.CLIENT)
public final class SuitThrottleClient {
    private static final double STEP = 0.1D;

    private SuitThrottleClient() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        int change = 0;
        while (SuitThrottleKeys.THROTTLE_UP.consumeClick()) {
            change++;
        }
        while (SuitThrottleKeys.THROTTLE_DOWN.consumeClick()) {
            change--;
        }
        if (change != 0 && SurferBoardClient.riding(player)) {
            SurferBoardClient.shiftGear(player, change);
            return;
        }
        if (change == 0 || !IronManSuits.isLoaded() || IronManSuits.fullSuitId(player) == null) {
            return;
        }
        double throttle = Math.round((FlightClientConfig.suitThrottle() + change * STEP) * 10.0D) / 10.0D;
        FlightClientConfig.setSuitThrottle(throttle);
        int percent = Math.round(FlightClientConfig.suitThrottle() * 100.0F);
        player.displayClientMessage(Component.translatable("message.integrated_superheroes.suit_throttle", percent), true);
    }
}
