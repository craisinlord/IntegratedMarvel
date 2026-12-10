package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.tintankgames.marvel.core.components.MarvelDataComponents;

public final class RoyalIronManSuits {
    public static final String ASSAILANT = "royal_assailant_iron_man";
    public static final String GUARDIAN = "royal_guardian_iron_man";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(IntegratedSuperheroes.MODID);
    private static final int DURABILITY = 60;

    public static final TagKey<Item> ASSAILANT_ARMOR = tag(ASSAILANT + "_armor");
    public static final TagKey<Item> GUARDIAN_ARMOR = tag(GUARDIAN + "_armor");

    public static final DeferredItem<Item> ASSAILANT_HELMET = piece(ASSAILANT, 101, ASSAILANT_ARMOR, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> ASSAILANT_CHESTPLATE = piece(ASSAILANT, 101, ASSAILANT_ARMOR, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> ASSAILANT_LEGGINGS = piece(ASSAILANT, 101, ASSAILANT_ARMOR, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> ASSAILANT_BOOTS = piece(ASSAILANT, 101, ASSAILANT_ARMOR, ArmorItem.Type.BOOTS);
    public static final DeferredItem<Item> GUARDIAN_HELMET = piece(GUARDIAN, 100, GUARDIAN_ARMOR, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> GUARDIAN_CHESTPLATE = piece(GUARDIAN, 100, GUARDIAN_ARMOR, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> GUARDIAN_LEGGINGS = piece(GUARDIAN, 100, GUARDIAN_ARMOR, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> GUARDIAN_BOOTS = piece(GUARDIAN, 100, GUARDIAN_ARMOR, ArmorItem.Type.BOOTS);

    private RoyalIronManSuits() {
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, IntegratedSuperheroes.id(path));
    }

    private static DeferredItem<Item> piece(String suit, int markNumber, TagKey<Item> armorTag, ArmorItem.Type type) {
        return ITEMS.register(suit + "_" + type.getName(), () -> {
            Item.Properties properties = new Item.Properties()
                    .durability(type.getDurability(DURABILITY))
                    .rarity(Rarity.EPIC)
                    .fireResistant();
            if (type == ArmorItem.Type.HELMET) {
                properties.component(MarvelDataComponents.HELMET_OPEN, false);
            }
            return new RoyalIronManSuitItem(suit, markNumber, armorTag, type, properties);
        });
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
