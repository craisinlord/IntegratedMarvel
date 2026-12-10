package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

@EventBusSubscriber(modid = IntegratedSuperheroes.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class SuitThrottleKeys {
    public static final String CATEGORY = "key.categories.integrated_superheroes.suit";
    public static final KeyMapping THROTTLE_UP = new KeyMapping("key.integrated_superheroes.suit_throttle_up",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_EQUALS, CATEGORY);
    public static final KeyMapping THROTTLE_DOWN = new KeyMapping("key.integrated_superheroes.suit_throttle_down",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_MINUS, CATEGORY);

    private SuitThrottleKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(THROTTLE_UP);
        event.register(THROTTLE_DOWN);
    }
}
