package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.tintankgames.marvel.world.item.MarvelArmorMaterials;
import net.tintankgames.marvel.world.item.MarvelItems;
import net.tintankgames.marvel.world.item.SummonableIronManSuitItem;
import net.tintankgames.marvel.world.item.component.SuitPartItem;

import java.util.List;

public class RoyalIronManSuitItem extends SummonableIronManSuitItem {
    private final String suit;
    private final int markNumber;
    private String nameKey;

    public RoyalIronManSuitItem(String suit, int markNumber, TagKey<Item> armorTag, Type type, Properties properties) {
        super(
                MarvelArmorMaterials.IRON_MAN_DIAMOND,
                type,
                armorTag,
                List.of(),
                List.of(
                        new SuitPartItem(Type.CHESTPLATE, 3, MarvelItems.REPULSOR.toStack()),
                        new SuitPartItem(Type.CHESTPLATE, 5, MarvelItems.REPULSOR.toStack()),
                        new SuitPartItem(Type.CHESTPLATE, 0, MarvelItems.UNIBEAM.toStack())
                ),
                properties
        );
        this.suit = suit;
        this.markNumber = markNumber;
    }

    @Override
    public String getDescriptionId() {
        if (nameKey == null) {
            nameKey = Util.makeDescriptionId("item", BuiltInRegistries.ITEM.getKey(this));
        }
        return nameKey;
    }

    @Override
    public Component mark() {
        return Component.translatable("container.suit_charger." + IntegratedSuperheroes.MODID + "." + suit);
    }

    @Override
    public Component hudMark() {
        return Component.translatable("gui.iron_man." + IntegratedSuperheroes.MODID + "." + suit);
    }

    @Override
    public Component sentryName() {
        return Component.translatable("entity." + IntegratedSuperheroes.MODID + ".iron_man_sentry." + suit);
    }

    @Override
    public int markNumber() {
        return markNumber;
    }

    @Override
    public Component veronicaName() {
        return Component.translatable("gui.veronica." + IntegratedSuperheroes.MODID + "." + suit);
    }
}
