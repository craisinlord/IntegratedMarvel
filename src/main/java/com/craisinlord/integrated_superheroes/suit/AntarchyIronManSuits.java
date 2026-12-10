package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.tintankgames.marvel.core.components.MarvelDataComponents;


public final class AntarchyIronManSuits {
    public static final String NIGHTMARE = "nightmare_iron_man";
    public static final String BLOOD_CRYSTAL = "blood_crystal_iron_man";
    public static final String PRIMORDIAL = "primordial_iron_man";
    public static final String TIGERS_EYE = "tigers_eye_iron_man";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(IntegratedSuperheroes.MODID);
    private static final int DURABILITY = 40;

    static {
        set(NIGHTMARE, (type, props) -> new RoyalIronManSuitItem(NIGHTMARE, 102, tag(NIGHTMARE), type, props));
        set(BLOOD_CRYSTAL, (type, props) -> new AntarchyIronManSuitItem(BLOOD_CRYSTAL, tag(BLOOD_CRYSTAL), type, props));
        set(PRIMORDIAL, (type, props) -> new AntarchySentryIronManSuitItem(PRIMORDIAL, 103, true, tag(PRIMORDIAL), type, props));
        set(TIGERS_EYE, (type, props) -> new AntarchySentryIronManSuitItem(TIGERS_EYE, 104, false, tag(TIGERS_EYE), type, props));
    }

    private AntarchyIronManSuits() {
    }

    private interface Factory {
        Item create(ArmorItem.Type type, Item.Properties properties);
    }

    private static TagKey<Item> tag(String suit) {
        return TagKey.create(Registries.ITEM, IntegratedSuperheroes.id(suit + "_armor"));
    }

    private static void set(String suit, Factory factory) {
        for (ArmorItem.Type type : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS}) {
            ITEMS.register(suit + "_" + type.getName(), () -> {
                Item.Properties properties = new Item.Properties()
                        .durability(type.getDurability(DURABILITY))
                        .rarity(Rarity.RARE);
                if (type == ArmorItem.Type.HELMET) {
                    properties.component(MarvelDataComponents.HELMET_OPEN, false);
                }
                return factory.create(type, properties);
            });
        }
    }

    public static boolean isPiece(Object item, String suit) {
        if (!(item instanceof Item real)) {
            return false;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(real);
        return IntegratedSuperheroes.MODID.equals(key.getNamespace()) && key.getPath().startsWith(suit + "_");
    }

    public static boolean wearing(LivingEntity living, String suit) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!isPiece(living.getItemBySlot(slot).getItem(), suit)) {
                return false;
            }
        }
        return true;
    }

    public static int pieces(LivingEntity living, String suit) {
        int count = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (isPiece(living.getItemBySlot(slot).getItem(), suit)) {
                count++;
            }
        }
        return count;
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
