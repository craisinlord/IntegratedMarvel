package com.craisinlord.integrated_superheroes.compat.thematic;

import com.craisinlord.integrated_superheroes.villain.VillainConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class BossKit {
    static final String PERSISTED = "PlayerPersisted";

    private BossKit() {
    }

    static CompoundTag persisted(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(PERSISTED, Tag.TAG_COMPOUND)) {
            root.put(PERSISTED, new CompoundTag());
        }
        return root.getCompound(PERSISTED);
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    static void drop(LivingDropsEvent event, ServerLevel level, LivingEntity at, ItemStack stack, UUID owner) {
        if (stack.isEmpty() || stack.is(Items.AIR)) {
            return;
        }
        ItemEntity item = new ItemEntity(level, at.getX(), at.getY(0.5D), at.getZ(), stack);
        item.setDefaultPickUpDelay();
        if (owner != null) {
            item.setTarget(owner);
            item.setUnlimitedLifetime();
        }
        event.getDrops().add(item);
    }

    static ItemStack randomPoster(ServerLevel level) {
        List<Item> posters = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
            if ("thematic".equals(key.getNamespace()) && key.getPath().startsWith("poster_")) {
                posters.add(item);
            }
        }
        return posters.isEmpty() ? ItemStack.EMPTY : new ItemStack(posters.get(level.random.nextInt(posters.size())));
    }

    static float cap(ArrayDeque<long[]> hits, Mob mob, float amount, long now, boolean open, double perHit, double dps) {
        if (open) {
            return Math.min(amount * 2.0F, (float) perHit * 2.0F);
        }
        amount = Math.min(amount, (float) perHit);
        while (!hits.isEmpty() && now - hits.peekFirst()[0] > 100L) {
            hits.pollFirst();
        }
        float sum = 0.0F;
        for (long[] hit : hits) {
            sum += Float.intBitsToFloat((int) hit[1]);
        }
        int nearby = mob.level().getEntitiesOfClass(Player.class, mob.getBoundingBox().inflate(32.0D),
                player -> player.isAlive() && !player.isSpectator()).size();
        float budget = (float) (dps * 5.0D * (1.0D + VillainConfig.THEMATIC_CAP_PER_EXTRA_PLAYER.get() * Math.max(0, nearby - 1)));
        amount = Math.max(0.0F, Math.min(amount, budget - sum));
        hits.addLast(new long[]{now, Float.floatToIntBits(amount)});
        return amount;
    }

    static void readUuids(CompoundTag tag, String key, Set<UUID> into) {
        for (Tag entry : tag.getList(key, Tag.TAG_STRING)) {
            try {
                into.add(UUID.fromString(entry.getAsString()));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    static void writeUuids(CompoundTag tag, String key, Set<UUID> from) {
        ListTag list = new ListTag();
        for (UUID id : from) {
            list.add(StringTag.valueOf(id.toString()));
        }
        tag.put(key, list);
    }

    public static boolean snapped(LivingEntity target) {
        return DoomBoss.snapped(target) || VaderBoss.snapped(target);
    }

    public static boolean frozenImmune(net.minecraft.world.entity.Entity target) {
        return DoomBoss.isDoom(target) || VaderBoss.isVader(target);
    }
}
