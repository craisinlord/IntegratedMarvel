package com.craisinlord.integrated_superheroes.gauntlet;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.craisinlord.integrated_superheroes.gauntlet.InfinityGauntletStones;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = IntegratedSuperheroes.MODID, value = Dist.CLIENT)
public final class GauntletInputClientEvents {
    private static MindControlInputPayload lastMindInput;
    private static long pryStartedAt = -1L;
    private static String pryStone = "";
    private static boolean pryLocked;

    private GauntletInputClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            lastMindInput = null;
            pryStartedAt = -1L;
            return;
        }
        tickPry(minecraft);
        if (minecraft.screen == null && GauntletKeyMappings.PREVIOUS_STONE.consumeClick()) {
            PacketDistributor.sendToServer(new GauntletInputPayload(GauntletAbilityController.PREVIOUS_STONE, 0.0D));
        }
        if (minecraft.screen == null && GauntletKeyMappings.NEXT_STONE.consumeClick()) {
            PacketDistributor.sendToServer(new GauntletInputPayload(GauntletAbilityController.NEXT_STONE, 0.0D));
        }
        if (minecraft.screen == null && GauntletKeyMappings.PREVIOUS_ABILITY.consumeClick()) {
            PacketDistributor.sendToServer(new GauntletInputPayload(GauntletAbilityController.PREVIOUS_ABILITY, 0.0D));
        }
        if (minecraft.screen == null && GauntletKeyMappings.NEXT_ABILITY.consumeClick()) {
            PacketDistributor.sendToServer(new GauntletInputPayload(GauntletAbilityController.NEXT_ABILITY, 0.0D));
        }
        var gauntlet = InfinityGauntletStones.equippedGauntlet(minecraft.player);
        if (minecraft.screen == null && GauntletKeyMappings.SPACE_DESTINATION.consumeClick()
                && InfinityGauntletStones.hasStone(gauntlet, "space")
                && InfinityGauntletStones.selectedStone(gauntlet).equals("space")) {
            minecraft.setScreen(new SpaceDestinationScreen());
        }
        if (MindControlClientState.state().controlled()) {
            minecraft.player.setYRot(MindControlClientState.state().yaw());
            minecraft.player.setXRot(MindControlClientState.state().pitch());
            minecraft.player.setSprinting(MindControlClientState.state().sprint());
        }
        if (MindLinkClient.active() || MindControlClientState.controlling()
                && !gauntlet.isEmpty() && InfinityGauntletStones.hasStone(gauntlet, "mind")) {
            MindControlInputPayload input = new MindControlInputPayload(
                    minecraft.screen == null && minecraft.options.keyUp.isDown(),
                    minecraft.screen == null && minecraft.options.keyDown.isDown(),
                    minecraft.screen == null && minecraft.options.keyLeft.isDown(),
                    minecraft.screen == null && minecraft.options.keyRight.isDown(),
                    minecraft.screen == null && minecraft.options.keyJump.isDown(),
                    minecraft.screen == null && minecraft.options.keySprint.isDown(),
                    minecraft.screen == null && minecraft.options.keyAttack.isDown(),
                    minecraft.player.getYRot(), minecraft.player.getXRot());
            if (!input.equals(lastMindInput)) {
                PacketDistributor.sendToServer(input);
                lastMindInput = input;
            }
        } else {
            lastMindInput = null;
        }
    }

    private static void tickPry(Minecraft minecraft) {
        var held = minecraft.player.getMainHandItem();
        boolean keys = minecraft.screen == null && minecraft.options.keyShift.isDown() && GauntletKeyMappings.ABILITY_INFO.isDown();
        if (!keys) pryLocked = false;
        if (pryStartedAt >= 0L && InfinityGauntletStones.isGauntlet(held) && !InfinityGauntletStones.hasStone(held, pryStone)) {
            pryStartedAt = -1L;
            pryStone = "";
            pryLocked = true;
        }
        String stone = InfinityGauntletStones.isGauntlet(held) ? InfinityGauntletStones.selectedStone(held) : "";
        boolean wanted = keys && !pryLocked && !stone.isEmpty() && InfinityGauntletStones.hasStone(held, stone);
        if (wanted && (pryStartedAt < 0L || !stone.equals(pryStone))) {
            if (pryStartedAt >= 0L) PacketDistributor.sendToServer(new GauntletInputPayload(GauntletAbilityController.PRY_STOP, 0.0D));
            pryStartedAt = minecraft.player.level().getGameTime();
            pryStone = stone;
            PacketDistributor.sendToServer(new GauntletInputPayload(GauntletAbilityController.PRY_START, 0.0D));
        } else if (!wanted && pryStartedAt >= 0L) {
            pryStartedAt = -1L;
            pryStone = "";
            PacketDistributor.sendToServer(new GauntletInputPayload(GauntletAbilityController.PRY_STOP, 0.0D));
        }
    }

    public static float pryProgress(Minecraft minecraft) {
        if (pryStartedAt < 0L || minecraft.level == null) return -1.0F;
        return Math.clamp((minecraft.level.getGameTime() - pryStartedAt) / (float) GauntletPry.PRY_TICKS, 0.0F, 1.0F);
    }

    public static String pryStone() {
        return pryStone;
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null || !GauntletKeyMappings.SCROLL_MODIFIER.isDown()) return;
        if (!GauntletAbilityController.hasScroll(minecraft.player)) return;
        event.setCanceled(true);
        double delta = Math.clamp(event.getScrollDeltaY(), -1.0D, 1.0D);
        if (delta == 0.0D) return;
        PacketDistributor.sendToServer(new GauntletInputPayload(GauntletAbilityController.ABILITY_SCROLL, delta));
    }
}
