package com.craisinlord.integrated_superheroes.gauntlet;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public record GauntletCast(ServerPlayer player, ItemStack gauntlet, GauntletAbility ability, GauntletTier tier,
                           boolean crouching) {
    public ServerLevel level() {
        return player.serverLevel();
    }

    public boolean infinity() {
        return tier.infinity();
    }

    public double power() {
        return tier.power();
    }

    public double extent(double base, double infinityValue) {
        return tier.extent(base, infinityValue);
    }

    public int extent(int base, int infinityValue) {
        return tier.extent(base, infinityValue);
    }

    public long extent(long base, long infinityValue) {
        return tier.extent(base, infinityValue);
    }

    public void cooldown() {
        GauntletAbilityController.addAbilityCooldown(player, ability.stone(), ability.index(), ability.cooldownTicks(tier));
    }

    public void cooldown(int ticks) {
        GauntletAbilityController.addAbilityCooldown(player, ability.stone(), ability.index(), tier.cooldown(ticks));
    }

    public void refundCooldown() {
        GauntletAbilityController.clearAbilityCooldown(player, ability.stone(), ability.index());
    }

    public boolean onCooldown() {
        return GauntletAbilityController.isAbilityOnCooldown(player, ability.stone(), ability.index());
    }

    public void message(String key, Object... args) {
        player.displayClientMessage(Component.translatable("message.integrated_superheroes.gauntlet." + key, args), true);
    }
}
