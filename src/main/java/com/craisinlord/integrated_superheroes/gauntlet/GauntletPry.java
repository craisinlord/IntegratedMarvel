package com.craisinlord.integrated_superheroes.gauntlet;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GauntletPry {
    public static final int PRY_TICKS = 100;
    private static final Map<UUID, Pry> PRYING = new ConcurrentHashMap<>();

    private GauntletPry() {
    }

    public static void start(ServerPlayer player) {
        ItemStack gauntlet = player.getMainHandItem();
        if (!InfinityGauntletStones.isGauntlet(gauntlet)) return;
        String stone = InfinityGauntletStones.selectedStone(gauntlet);
        if (!InfinityGauntletStones.hasStone(gauntlet, stone)) return;
        PRYING.put(player.getUUID(), new Pry(stone, player.getInventory().selected, now(player)));
        GauntletFx.sound(player.serverLevel(), player.position(), SoundEvents.GRINDSTONE_USE, 0.8F, 0.6F);
    }

    public static void stop(ServerPlayer player) {
        PRYING.remove(player.getUUID());
    }

    public static void tick(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Pry>> iterator = PRYING.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Pry> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Pry pry = entry.getValue();
            ItemStack gauntlet = player == null ? ItemStack.EMPTY : player.getMainHandItem();
            if (player == null || !player.isAlive() || !player.isShiftKeyDown() && now(player) - pry.startedAt() > 5L
                    || player.getInventory().selected != pry.slot()
                    || !InfinityGauntletStones.isGauntlet(gauntlet)
                    || !pry.stone().equals(InfinityGauntletStones.selectedStone(gauntlet))
                    || !InfinityGauntletStones.hasStone(gauntlet, pry.stone())) {
                iterator.remove();
                continue;
            }
            long elapsed = now(player) - pry.startedAt();
            Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.8D)).add(0.0D, -0.4D, 0.0D);
            if (elapsed % 5L == 0L) {
                GauntletFx.burst(player.serverLevel(), hand, pry.stone(), 4 + (int) (elapsed / 10L), 0.1D + elapsed / 400.0D);
                GauntletFx.sound(player.serverLevel(), hand, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.5F,
                        0.6F + elapsed / (float) PRY_TICKS);
            }
            if (elapsed % 20L == 0L) {
                GauntletFx.shake(player.serverLevel(), player.position(), 0.1F + elapsed / 400.0F, 20, 4.0F);
            }
            if (elapsed >= PRY_TICKS) {
                iterator.remove();
                finish(player, gauntlet, pry.stone());
            }
        }
    }

    private static void finish(ServerPlayer player, ItemStack gauntlet, String stone) {
        GauntletAbilityController.releaseStone(player, stone);
        ItemStack removed = InfinityGauntletStones.removeStone(gauntlet, stone);
        if (removed.isEmpty()) return;
        Component name = removed.getHoverName();
        if (!player.getInventory().add(removed)) player.drop(removed, false);
        Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.8D)).add(0.0D, -0.4D, 0.0D);
        GauntletFx.burst(player.serverLevel(), hand, stone, 40, 0.5D);
        GauntletFx.sound(player.serverLevel(), hand, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.2F, 0.7F);
        player.displayClientMessage(Component.translatable("message.integrated_superheroes.gauntlet.stone_pried", name), true);
    }

    public static void clearPlayer(UUID playerId) {
        PRYING.remove(playerId);
    }

    public static void clear() {
        PRYING.clear();
    }

    private static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    private record Pry(String stone, int slot, long startedAt) {
    }
}
