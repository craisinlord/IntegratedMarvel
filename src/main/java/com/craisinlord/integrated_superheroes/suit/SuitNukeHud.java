package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.craisinlord.integrated_superheroes.hero.HeroPowers;
import com.craisinlord.integrated_superheroes.hero.HeroSlotsClient;
import com.stxllarplanes.marvellegacy.data.PlayerData;
import com.stxllarplanes.marvellegacy.power.Power;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid = IntegratedSuperheroes.MODID, value = Dist.CLIENT)
public final class SuitNukeHud {
    private static final long STALE_MILLIS = 5000L;

    private SuitNukeHud() {
    }

    @SubscribeEvent
    public static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(IntegratedSuperheroes.MODID, "suit_nuke"), SuitNukeHud::render);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SuitNukePayload.accept(SuitNukePayload.NONE);
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        SuitNukePayload countdown = SuitNukePayload.current();
        LocalPlayer player = Minecraft.getInstance().player;
        if (countdown.ticks() <= 0 || player == null || Minecraft.getInstance().options.hideGui) {
            return;
        }
        long elapsed = System.currentTimeMillis() - SuitNukePayload.receivedAt();
        if (elapsed > STALE_MILLIS) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        Component title = Component.translatable("gui.integrated_superheroes.nuke.title");
        Component seconds = Component.literal(Integer.toString(Mth.positiveCeilDiv(countdown.ticks(), 20)));
        Component cancel = Component.translatable("gui.integrated_superheroes.nuke.cancel", cancelKey(player));
        int cancelWidth = font.width(cancel) * 2 + 20;
        int width = Math.max(cancelWidth, font.width(title) * 2) + 20;
        int height = 106;
        float fit = Math.min(1.0F, (graphics.guiWidth() - 8) / (float) width);
        boolean flash = elapsed % 1000L < 500L;

        graphics.pose().pushPose();
        graphics.pose().translate(graphics.guiWidth() / 2.0F, graphics.guiHeight() * 0.12F, 0.0F);
        graphics.pose().scale(fit, fit, 1.0F);
        int left = -width / 2;
        graphics.fill(left, 0, left + width, height, 0xD0100000);
        graphics.renderOutline(left, 0, width, height, flash ? 0xFFFF3030 : 0xFF801010);
        centered(graphics, font, title, 8, 2.0F, flash ? 0xFFFF5050 : 0xFFFFC040);
        centered(graphics, font, seconds, 29, 4.0F, 0xFFFFFFFF);

        float remaining = Mth.clamp((countdown.ticks() - Math.min(elapsed, 1000L) / 50.0F) / countdown.total(), 0.0F, 1.0F);
        int barWidth = width - 20;
        graphics.fill(left + 10, 65, left + 10 + barWidth, 68, 0xFF401010);
        graphics.fill(left + 10, 65, left + 10 + Math.round(barWidth * remaining), 68, 0xFFFF3030);

        int buttonLeft = -cancelWidth / 2;
        graphics.fill(buttonLeft, 74, buttonLeft + cancelWidth, 99, 0xFFC01818);
        graphics.renderOutline(buttonLeft, 74, cancelWidth, 25, 0xFFFFFFFF);
        centered(graphics, font, cancel, 79, 2.0F, 0xFFFFFFFF);
        graphics.pose().popPose();
    }

    private static void centered(GuiGraphics graphics, Font font, Component text, int y, float scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, -font.width(text) / 2, 0, color, true);
        graphics.pose().popPose();
    }

    private static Component cancelKey(LocalPlayer player) {
        PlayerData data = HeroPowers.data(player);
        KeyMapping[] keys = HeroSlotsClient.slotKeys();
        for (int slot = 0; slot < keys.length && slot < data.getActivePowers().size(); slot++) {
            Power power = data.getActivePower(slot);
            if (power != null && SuitAbilities.NUCLEAR_MISSILE.equals(power.getName())) {
                return keys[slot].getTranslatedKeyMessage();
            }
        }
        return Component.literal("?");
    }
}
