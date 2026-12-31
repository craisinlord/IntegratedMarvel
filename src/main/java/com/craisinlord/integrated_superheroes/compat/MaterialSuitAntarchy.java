package com.craisinlord.integrated_superheroes.compat;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.bloodglass.BloodglassAccess;
import com.craisinlord.antarchy.content.effect.RoyalKneelManager;
import com.craisinlord.antarchy.content.enchantment.AntarchyEnchantments;
import com.craisinlord.antarchy.content.item.RoyalAssailantArmorItem;
import com.craisinlord.antarchy.content.item.TigerEyeArmorUtil;
import com.craisinlord.antarchy.content.item.royal.RoyalGearHelper;
import com.craisinlord.antarchy.content.network.BloodglassStatePayload;
import com.craisinlord.antarchy.content.tigereye.TigerEyeCamouflageController;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;

public final class MaterialSuitAntarchy {
    private static final Set<UUID> SUIT_INVERTERS = new HashSet<>();

    private MaterialSuitAntarchy() {
    }

    public static void nightmareBite(ServerLevel level, LivingEntity target) {
        double y = target.getY(0.55D);
        double spread = target.getBbWidth() * 0.4D;
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), y, target.getZ(), 2, spread, 0.2D, spread, 0.0D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, target.getX(), y, target.getZ(), 10, spread, 0.3D, spread, 0.02D);
        level.playSound(null, target.getX(), y, target.getZ(), AntarchySoundEvents.NIGHTMARE_BITE.get(), SoundSource.HOSTILE, 0.75F,
                0.86F + level.random.nextFloat() * 0.1F);
    }

    public static void dread(LivingEntity target, int ticks) {
        target.addEffect(new MobEffectInstance(AntarchyObjects.DREAD.get(), ticks, 0));
    }

    public static SoundEvent nightmareRoar() {
        return AntarchySoundEvents.NIGHTMARE_ROAR.get();
    }

    public static SoundEvent heartBreak() {
        return AntarchySoundEvents.BLOODGLASS_WARD_HEART_BREAK.get();
    }

    public static ParticleOptions crystalShards() {
        return new BlockParticleOption(ParticleTypes.BLOCK,
                BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("antarchy", "blood_crystal_cluster")).defaultBlockState());
    }

    public static int spendBloodglass(ServerPlayer player) {
        if (!(player instanceof BloodglassAccess access)) {
            return 0;
        }
        int active = access.antarchy$getArmorShieldsActive();
        if (active <= 0) {
            return 0;
        }
        access.antarchy$setArmorShieldsActive(0);
        access.antarchy$setArmorShieldLostCount(access.antarchy$getArmorShieldLostCount() + active);
        access.antarchy$setArmorRechargeTimer(AntarchySettings.bloodCrystalArmorShieldRechargeTicks());
        PacketDistributor.sendToPlayer(player, new BloodglassStatePayload(access.antarchy$getTotalShieldsActive(), access.antarchy$getTotalShieldsMax()));
        return active;
    }

    public static void featherRising(Player player, ItemStack boots) {
        AntarchyEnchantments.ensure(boots, player.level().registryAccess(), AntarchyEnchantments.FEATHER_RISING, 1);
    }

    public static void royalUpkeep(Player player, BiPredicate<ItemStack, String> isPiece, String assailant, String guardian) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            boolean assailantPiece = isPiece.test(stack, assailant);
            if (assailantPiece || isPiece.test(stack, guardian)) {
                RoyalGearHelper.ensureRoyalArmorEnchantments(stack, player.level().registryAccess());
            }
            if (assailantPiece && slot == EquipmentSlot.FEET) {
                featherRising(player, stack);
            }
        }
        if (isPiece.test(player.getItemBySlot(EquipmentSlot.CHEST), assailant)) {
            SUIT_INVERTERS.add(player.getUUID());
        } else if (SUIT_INVERTERS.remove(player.getUUID()) && !RoyalAssailantArmorItem.isWearingChestplate(player)) {
            MobEffectInstance inverted = player.getEffect(AntarchyObjects.INVERTED_EFFECT.get());
            if (inverted != null && inverted.isInfiniteDuration()) {
                player.removeEffect(AntarchyObjects.INVERTED_EFFECT.get());
            }
        }
    }

    public static void toggleInversion(ServerPlayer player) {
        RoyalAssailantArmorItem.toggleInversion(player);
    }

    public static boolean royalKneel(ServerPlayer player) {
        return RoyalKneelManager.activate(player);
    }

    public static boolean camouflaged(Player player) {
        return TigerEyeArmorUtil.isAdaptiveCamouflageActive(player);
    }

    public static void breakCamouflage(ServerPlayer player) {
        TigerEyeCamouflageController.deactivate(player, true);
    }
}
