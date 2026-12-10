package com.craisinlord.integrated_superheroes.compat.thematic;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.craisinlord.integrated_superheroes.hero.EyeBeamClient;
import net.minecraft.resources.ResourceLocation;
import bond.thematic.api.client.GunClientHandler;
import com.craisinlord.integrated_superheroes.mixin.ThematicGunClientHandlerAccessor;
import com.craisinlord.integrated_superheroes.mixin.ThematicWalkControllerAccessor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.SeparateTransformsModel;

import java.lang.reflect.Field;

final class ThematicClientCompat {
    private static final ResourceLocation LEGACY_SEPARATE_TRANSFORMS = ResourceLocation.fromNamespaceAndPath("forge", "separate_transforms");

    private static Field consoleLastWorld;
    private static boolean consoleLookedUp;

    private ThematicClientCompat() {
    }

    static void register(IEventBus modBus) {
        modBus.addListener(ThematicClientCompat::onRegisterGeometryLoaders);
        modBus.addListener(ThematicClientCompat::onClientSetup);
        modBus.addListener(SuitPieceIcons::onRegisterExtensions);
        EyeBeamClient.setDrawer(ThematicEyeBeams::draw);
        ThematicAbilityKeys.register();
        NeoForge.EVENT_BUS.addListener(ThematicClientCompat::onLevelUnload);
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof ClientLevel level)) return;
        GunClientHandler handler = GunClientHandler.getInstance();
        if (handler != null) {
            ThematicGunClientHandlerAccessor access = (ThematicGunClientHandlerAccessor) (Object) handler;
            LivingEntity rendered = access.integratedSuperheroes$renderedEntity();
            if (rendered != null && rendered.level() == level) access.integratedSuperheroes$setRenderedEntity(null);
        }
        Entity akimbo = ThematicGunClientHandlerAccessor.integratedSuperheroes$akimboArmsFor();
        if (akimbo != null && akimbo.level() == level) ThematicGunClientHandlerAccessor.integratedSuperheroes$setAkimboArmsFor(null);
        clearConsoleWorld(level);
        Player bob = ThematicWalkControllerAccessor.integratedSuperheroes$bobCachePlayer();
        if (bob != null && bob.level() == level) ThematicWalkControllerAccessor.integratedSuperheroes$setBobCachePlayer(null);
    }

    private static void clearConsoleWorld(ClientLevel level) {
        if (!consoleLookedUp) {
            consoleLookedUp = true;
            try {
                Field f = Class.forName("bond.thematic.api.content.ability.console.client.overlay.ConsoleWorld").getDeclaredField("lastWorld");
                f.setAccessible(true);
                consoleLastWorld = f;
            } catch (ReflectiveOperationException | RuntimeException e) {
                IntegratedSuperheroes.LOGGER.debug("Thematic ConsoleWorld.lastWorld not found", e);
            }
        }
        if (consoleLastWorld == null) return;
        try {
            if (consoleLastWorld.get(null) == level) consoleLastWorld.set(null, null);
        } catch (IllegalAccessException e) {
            consoleLastWorld = null;
        }
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(ThematicAbilityHud::init);
    }

    private static void onRegisterGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        if (!ThematicOptions.on(ThematicOptions.LEGACY_GUN_MODELS)) {
            return;
        }
        try {
            event.register(LEGACY_SEPARATE_TRANSFORMS, SeparateTransformsModel.Loader.INSTANCE);
        } catch (IllegalArgumentException e) {
            IntegratedSuperheroes.LOGGER.debug("{} is already registered", LEGACY_SEPARATE_TRANSFORMS);
        }
    }
}
