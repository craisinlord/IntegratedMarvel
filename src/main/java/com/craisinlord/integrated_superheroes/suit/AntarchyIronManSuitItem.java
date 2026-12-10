package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.tintankgames.marvel.world.item.IronManSuitItem;
import net.tintankgames.marvel.world.item.MarvelArmorMaterials;
import net.tintankgames.marvel.world.item.MarvelItems;

import java.util.List;

public class AntarchyIronManSuitItem extends IronManSuitItem {
    private final String suit;
    private String nameKey;

    public AntarchyIronManSuitItem(String suit, TagKey<Item> armorTag, Type type, Properties properties) {
        super(MarvelArmorMaterials.IRON_MAN_IRON_DIAMOND, type, armorTag, List.of(),
                List.of(MarvelItems.REPULSOR.get(), MarvelItems.UNIBEAM.get()), properties);
        this.suit = suit;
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
}
