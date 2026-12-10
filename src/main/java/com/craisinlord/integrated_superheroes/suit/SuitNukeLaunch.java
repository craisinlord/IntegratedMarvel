package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.hero.HeroAbilities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

final class SuitNukeLaunch {
    private static final double REARM_SECONDS = 3.0D;
    private static final double WARNING_RANGE = 160.0D;

    private SuitNukeLaunch() {
    }

    static final class Countdown {
        private final ResourceKey<Level> dimension;
        private final int total;
        private int ticks;

        private Countdown(ResourceKey<Level> dimension, int total) {
            this.dimension = dimension;
            this.total = total;
            this.ticks = total;
        }
    }

    static SuitAbility.Result press(SuitContext context) {
        ServerPlayer player = context.player();
        int seconds = SuitAbilityConfig.NUCLEAR_COUNTDOWN_SECONDS.get();
        if (player == null) {
            return SuitMissileAbilities.nuclearMissile(context);
        }
        SuitStates.State state = SuitStates.get(player);
        if (state.nuke != null) {
            cancel(player, state);
            player.displayClientMessage(Component.translatable("message.integrated_superheroes.nuke_cancelled").withStyle(ChatFormatting.GREEN), true);
            return SuitAbility.Result.FAILED;
        }
        if (seconds <= 0) {
            return SuitMissileAbilities.nuclearMissile(context);
        }
        state.nuke = new Countdown(player.level().dimension(), seconds * 20);
        announce(player, state.nuke);
        return SuitAbility.Result.FAILED;
    }

    static void tick(LivingEntity caster, SuitStates.State state) {
        if (state.nuke == null || !(caster instanceof ServerPlayer player)) {
            return;
        }
        SuitContext context = player.isAlive() && !player.isSpectator() && player.level().dimension() == state.nuke.dimension
                ? SuitAbilities.context(player) : null;
        SuitAbility ability = SuitAbilities.get(SuitAbilities.NUCLEAR_MISSILE);
        if (context == null || !SuitAbilities.loadout(context.suitId()).contains(ability)) {
            cancel(player, state);
            return;
        }
        state.nuke.ticks--;
        if (state.nuke.ticks > 0) {
            if (state.nuke.ticks % 20 == 0) {
                announce(player, state.nuke);
            }
            return;
        }
        state.nuke = null;
        PacketDistributor.sendToPlayer(player, SuitNukePayload.NONE);
        double cost = ability.settings().get().energyCost().get();
        if (!SuitEnergy.has(context.chest(), cost)) {
            player.displayClientMessage(Component.literal("§cInsufficient suit power"), true);
            return;
        }
        SuitMissileAbilities.nuclearMissile(context);
        SuitEnergy.spend(context.chest(), cost);
        HeroAbilities.setCooldown(player, SuitAbilities.NUCLEAR_MISSILE, ability.settings().get().cooldownSeconds().get());
    }

    private static void cancel(ServerPlayer player, SuitStates.State state) {
        state.nuke = null;
        PacketDistributor.sendToPlayer(player, SuitNukePayload.NONE);
        HeroAbilities.setCooldown(player, SuitAbilities.NUCLEAR_MISSILE, REARM_SECONDS);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    private static void announce(ServerPlayer player, Countdown countdown) {
        PacketDistributor.sendToPlayer(player, new SuitNukePayload(countdown.ticks, countdown.total));
        int seconds = countdown.ticks / 20;
        float pitch = 2.0F - Math.min(1.0F, (seconds - 1) * 0.15F);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 3.0F, pitch);
        Component warning = Component.translatable("message.integrated_superheroes.nuke_warning", player.getDisplayName(), seconds)
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        for (ServerPlayer nearby : ((ServerLevel) player.level()).players()) {
            if (nearby != player && nearby.distanceToSqr(player) < WARNING_RANGE * WARNING_RANGE) {
                nearby.displayClientMessage(warning, true);
            }
        }
    }
}
