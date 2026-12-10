package com.craisinlord.integrated_superheroes.hero;

import com.craisinlord.integrated_superheroes.compat.ModCompat;
import com.craisinlord.integrated_superheroes.compat.ViltrumiteCompat;
import com.craisinlord.integrated_superheroes.compat.ViltrumiteInvasions;
import com.craisinlord.anthology.time.TimeDilationApi;
import com.craisinlord.integrated_superheroes.suit.PymAbilities;
import com.craisinlord.integrated_superheroes.suit.PymColony;
import com.craisinlord.integrated_superheroes.suit.SuitAbilities;
import com.craisinlord.integrated_superheroes.suit.SuitAbilityTracker;
import com.craisinlord.integrated_superheroes.suit.SuitPassives;
import com.craisinlord.integrated_superheroes.suit.SuitStates;
import com.stxllarplanes.marvellegacy.init.AttachmentsRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public final class HeroContent {
    private static final DeferredRegister.Items LEGACY_ITEMS = DeferredRegister.createItems(com.craisinlord.integrated_superheroes.IntegratedSuperheroes.MODID);
    private static final ResourceKey<CreativeModeTab> LEGACY_ITEM_TAB =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath("marvellegacy", "item_tab"));

    public static final DeferredItem<Item> SUPER_SOLDIER_SYRINGE = syringe("syringe_super_soldier_steve_rogers", SuperSoldierPower.ID);
    public static final DeferredItem<Item> PANTHER_SYRINGE = syringe("syringe_heart_shaped_herb_tchalla", PantherPower.ID);
    public static final DeferredItem<Item> DEADPOOL_SYRINGE = syringe("syringe_weapon_x_wade_wilson", DeadpoolPower.ID);
    public static final DeferredItem<Item> QUICKSILVER_SYRINGE = syringe("syringe_super_speed_pietro_maximoff", QuicksilverPower.ID);
    public static final DeferredItem<Item> CYCLOPS_SYRINGE = syringe("syringe_optic_blasts_scott_summers", CyclopsPower.ID);
    public static final DeferredItem<Item> BINARY_SYRINGE = syringe("syringe_binary_carol_danvers", BinaryPower.ID);
    public static final DeferredItem<Item> HULK_SYRINGE = syringe("syringe_gamma_mutation_bruce_banner", HulkPower.ID);
    public static final DeferredItem<Item> MAGNETO_SYRINGE = ModCompat.ALEXS_CAVES ? syringe("syringe_magnetism_erik_lehnsherr", MagnetoPower.ID) : null;
    public static final DeferredItem<Item> STORM_SYRINGE = syringe("syringe_weather_manipulation_ororo_munroe", StormPower.ID);
    public static final DeferredItem<Item> ICEMAN_SYRINGE = syringe("syringe_cryokinesis_bobby_drake", IcemanPower.ID);
    public static final DeferredItem<Item> SCARLET_WITCH_SYRINGE = syringe("syringe_chaos_magic_wanda_maximoff", ScarletWitchPower.ID);
    public static final DeferredItem<Item> COLOSSUS_SYRINGE = syringe("syringe_organic_steel_piotr_rasputin", ColossusPower.ID);
    public static final DeferredItem<Item> DAREDEVIL_SYRINGE = syringe("syringe_radar_sense_matt_murdock", DaredevilPower.ID);
    public static final DeferredItem<Item> KITTY_SYRINGE = syringe("syringe_phasing_kitty_pryde", KittyPower.ID);
    public static final DeferredItem<Item> SQUIRREL_GIRL_SYRINGE = syringe("syringe_squirrel_powers_doreen_green", SquirrelGirlPower.ID);
    public static final DeferredItem<Item> TORCH_SYRINGE = syringe("syringe_flame_on_johnny_storm", HumanTorchPower.ID);
    public static final DeferredItem<Item> SUE_SYRINGE = syringe("syringe_invisibility_sue_storm", InvisibleWomanPower.ID);
    public static final DeferredItem<Item> REED_SYRINGE = syringe("syringe_elasticity_reed_richards", MrFantasticPower.ID);
    public static final DeferredItem<Item> THING_SYRINGE = syringe("syringe_rock_hide_ben_grimm", ThingPower.ID);
    public static final DeferredItem<Item> GAMBIT_SYRINGE = syringe("syringe_kinetic_charge_remy_lebeau", GambitPower.ID);
    public static final DeferredItem<Item> ROGUE_SYRINGE = syringe("syringe_absorption_anna_marie", RoguePower.ID);
    public static final DeferredItem<Item> JUBILEE_SYRINGE = syringe("syringe_pyrotechnics_jubilation_lee", JubileePower.ID);
    public static final DeferredItem<Item> VILTRUMITE_SYRINGE = ModCompat.VILTRUMITE ? syringe("syringe_viltrumite_blood_omni_man", ViltrumitePower.ID) : null;
    public static final DeferredItem<Item> KRYPTONIAN_SYRINGE = thematicSyringe(KryptonianPower.ID);
    public static final DeferredItem<Item> MARTIAN_SYRINGE = thematicSyringe(MartianPower.ID);
    public static final DeferredItem<Item> SHAZAM_SYRINGE = thematicSyringe(ShazamPower.ID);
    public static final DeferredItem<Item> ATLANTEAN_SYRINGE = thematicSyringe(AtlanteanPower.ID);
    public static final DeferredItem<Item> AMAZON_SYRINGE = thematicSyringe(AmazonPower.ID);
    public static final DeferredItem<Item> SONIC_SYRINGE = thematicSyringe(SonicPower.ID);
    public static final DeferredItem<Item> HOMELANDER_SYRINGE = thematicSyringe(HomelanderPower.ID);
    public static final DeferredItem<Item> JUGGERNAUT_SYRINGE = thematicSyringe(JuggernautPower.ID);
    public static final DeferredItem<Item> BEAST_SYRINGE = thematicSyringe(BeastPower.ID);
    public static final DeferredItem<Item> NIGHTCRAWLER_SYRINGE = syringe("syringe_" + NightcrawlerPower.ID, NightcrawlerPower.ID);
    public static final DeferredItem<Item> ANGEL_SYRINGE = thematicSyringe(AngelPower.ID);
    public static final DeferredItem<Item> GHOST_RIDER_SYRINGE = thematicSyringe(GhostRiderPower.ID);
    public static final DeferredItem<Item> JEAN_GREY_SYRINGE = syringe("syringe_" + JeanGreyPower.ID, JeanGreyPower.ID);
    public static final DeferredItem<Item> PROFESSOR_X_SYRINGE = syringe("syringe_" + ProfessorXPower.ID, ProfessorXPower.ID);
    public static final DeferredItem<Item> SWAMP_THING_SYRINGE = thematicSyringe(SwampThingPower.ID);
    public static final DeferredItem<Item> GROOT_SYRINGE = thematicSyringe(GrootPower.ID);
    public static final DeferredItem<Item> SILVER_SURFER_SYRINGE = thematicSyringe(SilverSurferPower.ID);
    private static final List<DeferredItem<Item>> SYRINGES = java.util.stream.Stream.of(
            SUPER_SOLDIER_SYRINGE, PANTHER_SYRINGE, DEADPOOL_SYRINGE, QUICKSILVER_SYRINGE, CYCLOPS_SYRINGE, BINARY_SYRINGE,
            HULK_SYRINGE, MAGNETO_SYRINGE, STORM_SYRINGE, ICEMAN_SYRINGE, SCARLET_WITCH_SYRINGE, COLOSSUS_SYRINGE,
            DAREDEVIL_SYRINGE, KITTY_SYRINGE, SQUIRREL_GIRL_SYRINGE, TORCH_SYRINGE, SUE_SYRINGE, REED_SYRINGE, THING_SYRINGE,
            GAMBIT_SYRINGE, ROGUE_SYRINGE, JUBILEE_SYRINGE, VILTRUMITE_SYRINGE, KRYPTONIAN_SYRINGE, MARTIAN_SYRINGE, SHAZAM_SYRINGE,
            ATLANTEAN_SYRINGE, AMAZON_SYRINGE, SONIC_SYRINGE, HOMELANDER_SYRINGE, JUGGERNAUT_SYRINGE,BEAST_SYRINGE, NIGHTCRAWLER_SYRINGE, ANGEL_SYRINGE, GHOST_RIDER_SYRINGE, JEAN_GREY_SYRINGE, PROFESSOR_X_SYRINGE, SWAMP_THING_SYRINGE, GROOT_SYRINGE, SILVER_SURFER_SYRINGE).filter(java.util.Objects::nonNull).toList();

    private HeroContent() {
    }

    private static DeferredItem<Item> thematicSyringe(String heroId) {
        return ModCompat.THEMATIC ? syringe("syringe_" + heroId, heroId) : null;
    }

    private static DeferredItem<Item> syringe(String name, String heroId) {
        return LEGACY_ITEMS.register(name, () -> new HeroSyringeItem(new Item.Properties().stacksTo(1), heroId));
    }

    public static void register(IEventBus modEventBus) {
        HeroPowers.registerLegacyHero("spider_powers_peter_parker", MarvelBalanceConfig.SPIDER_POWERS);
        HeroPowers.registerLegacyHero("weapon_x_logan", MarvelBalanceConfig.WEAPON_X_LOGAN);
        HeroPowers.register(SuperSoldierPower.create(SUPER_SOLDIER_SYRINGE));
        HeroPowers.register(PantherPower.create(PANTHER_SYRINGE));
        HeroPowers.register(DeadpoolPower.create(DEADPOOL_SYRINGE));
        HeroPowers.register(QuicksilverPower.create(QUICKSILVER_SYRINGE));
        HeroPowers.register(CyclopsPower.create(CYCLOPS_SYRINGE));
        HeroPowers.register(BinaryPower.create(BINARY_SYRINGE));
        HeroPowers.register(HulkPower.create(HULK_SYRINGE));
        if (ModCompat.ALEXS_CAVES) {
            HeroPowers.register(MagnetoPower.create(MAGNETO_SYRINGE));
        }
        HeroPowers.register(StormPower.create(STORM_SYRINGE));
        HeroPowers.register(IcemanPower.create(ICEMAN_SYRINGE));
        HeroPowers.register(ScarletWitchPower.create(SCARLET_WITCH_SYRINGE));
        HeroPowers.register(ColossusPower.create(COLOSSUS_SYRINGE));
        HeroPowers.register(DaredevilPower.create(DAREDEVIL_SYRINGE));
        HeroPowers.register(KittyPower.create(KITTY_SYRINGE));
        HeroPowers.register(SquirrelGirlPower.create(SQUIRREL_GIRL_SYRINGE));
        HeroPowers.register(HumanTorchPower.create(TORCH_SYRINGE));
        HeroPowers.register(InvisibleWomanPower.create(SUE_SYRINGE));
        HeroPowers.register(MrFantasticPower.create(REED_SYRINGE));
        HeroPowers.register(ThingPower.create(THING_SYRINGE));
        HeroPowers.register(GambitPower.create(GAMBIT_SYRINGE));
        HeroPowers.register(RoguePower.create(ROGUE_SYRINGE));
        HeroPowers.register(JubileePower.create(JUBILEE_SYRINGE));
        HeroPowers.register(NightcrawlerPower.create(NIGHTCRAWLER_SYRINGE));
        HeroPowers.register(JeanGreyPower.create(JEAN_GREY_SYRINGE));
        HeroPowers.register(ProfessorXPower.create(PROFESSOR_X_SYRINGE));
        if (ModCompat.THEMATIC) {
            HeroPowers.register(KryptonianPower.create(KRYPTONIAN_SYRINGE));
            HeroPowers.register(MartianPower.create(MARTIAN_SYRINGE));
            HeroPowers.register(ShazamPower.create(SHAZAM_SYRINGE));
            HeroPowers.register(AtlanteanPower.create(ATLANTEAN_SYRINGE));
            HeroPowers.register(AmazonPower.create(AMAZON_SYRINGE));
            HeroPowers.register(SonicPower.create(SONIC_SYRINGE));
            HeroPowers.register(HomelanderPower.create(HOMELANDER_SYRINGE));
            HeroPowers.register(JuggernautPower.create(JUGGERNAUT_SYRINGE));
            HeroPowers.register(AngelPower.create(ANGEL_SYRINGE));
            HeroPowers.register(GhostRiderPower.create(GHOST_RIDER_SYRINGE));
            HeroPowers.register(SwampThingPower.create(SWAMP_THING_SYRINGE));
            HeroPowers.register(SilverSurferPower.create(SILVER_SURFER_SYRINGE));
            HeroPowers.register(GrootPower.create(GROOT_SYRINGE));
            HeroPowers.register(BeastPower.create(BEAST_SYRINGE));
        }
        if (ModCompat.VILTRUMITE) {
            HeroPowers.register(ViltrumitePower.create(VILTRUMITE_SYRINGE));
            ViltrumiteCompat.register();
            ViltrumiteInvasions.register();
        }

        LEGACY_ITEMS.register(modEventBus);
        com.craisinlord.integrated_superheroes.hero.skin.SkinData.register(modEventBus);
        modEventBus.addListener(HeroContent::commonSetup);
        NeoForge.EVENT_BUS.addListener(HeroContent::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(HeroContent::onAnyPlayerTick);
        NeoForge.EVENT_BUS.addListener(HeroContent::onServerTick);
        NeoForge.EVENT_BUS.addListener(HeroContent::onLevelTickStart);
        NeoForge.EVENT_BUS.addListener(HeroContent::onLevelTick);
        NeoForge.EVENT_BUS.addListener(HeroContent::onLogin);
        NeoForge.EVENT_BUS.addListener(HeroContent::onLogout);
        NeoForge.EVENT_BUS.addListener(HeroContent::onChangeDimension);
        NeoForge.EVENT_BUS.addListener(HeroContent::onRespawn);
        NeoForge.EVENT_BUS.addListener(HeroContent::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(HeroContent::onDeath);
        NeoForge.EVENT_BUS.addListener(HeroContent::onJump);
        NeoForge.EVENT_BUS.addListener(HeroContent::onJoinLevel);
        NeoForge.EVENT_BUS.addListener(TempBlocks::onServerStopping);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ServerState::onServerStopped);
        HealingFactor.register();
        DeadpoolPower.registerEvents();
        NightcrawlerPower.registerEvents();
        NeoForge.EVENT_BUS.addListener(TempBlocks::onBreak);
        NeoForge.EVENT_BUS.addListener(KittyPower::onAttack);
        NeoForge.EVENT_BUS.addListener(KittyPower::onUseItem);
        NeoForge.EVENT_BUS.addListener(KittyPower::onJoin);
        if (com.craisinlord.integrated_superheroes.compat.ModCompat.SCORCHED_GUNS) {
            com.craisinlord.integrated_superheroes.compat.ScorchedGunsPhase.register();
        }
        NeoForge.EVENT_BUS.addListener(KittyPower::onUseBlock);
        NeoForge.EVENT_BUS.addListener(KittyPower::onUseEntity);
        NeoForge.EVENT_BUS.addListener(KittyPower::onBreakSpeed);
        NeoForge.EVENT_BUS.addListener(KittyPower::onBreak);
        NeoForge.EVENT_BUS.addListener(KittyPower::onPlace);
        NeoForge.EVENT_BUS.addListener(KittyPower::onTarget);
        NeoForge.EVENT_BUS.addListener(HumanTorchPower::onImpact);
        NeoForge.EVENT_BUS.addListener(IcemanPower::onProjectile);
        NeoForge.EVENT_BUS.addListener(GambitPower::onImpact);
        NeoForge.EVENT_BUS.addListener(GambitPower::onLeave);
        RoguePower.registerEvents();
        HeroAdvancements.register();
        NeoForge.EVENT_BUS.addListener(InvisibleWomanPower::onAttack);
        NeoForge.EVENT_BUS.addListener(InvisibleWomanPower::onTarget);
        SuitStates.registerEvents();
        com.craisinlord.integrated_superheroes.suit.SuitPowerItems.registerEvents();
        if (ModCompat.ANTARCHY) {
            PymAbilities.registerWheels();
            PymColony.register();
        }
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(HeroPowers::registerLegacyPowerEntries);
        event.enqueueWork(SuitAbilities::registerLegacyPowerEntries);
        event.enqueueWork(RogueMemories::registerAll);
        if (ModCompat.VILTRUMITE) {
            event.enqueueWork(ViltrumiteCompat::configure);
        }
        try {
            TimeDilationApi.addHorizontalOnlyMovement(entity -> entity instanceof Player player
                    && player.hasData(AttachmentsRegistry.PLAYER_DATA.get())
                    && QuicksilverPower.ID.equals(player.getData(AttachmentsRegistry.PLAYER_DATA.get()).getPrimaryPower()));
        } catch (LinkageError ignored) {
        }
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(LEGACY_ITEM_TAB)) {
            SYRINGES.forEach(syringe -> event.accept(syringe.get()));
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % 20 == 0) {
            HeroPowers.syncStats(player);
        }
        if (player.tickCount % 100 == 0) {
            HeroPowers.pruneStale(player);
        }
        HeroAbilities.tickDash(player);
        HeroAnimations.tick(player);
        HeroGrapple.tick(player);
        ColossusPower.tickFastball(player);
        KittyPower.tickAny(player);
        SuitAbilityTracker.tick(player);
        com.craisinlord.integrated_superheroes.suit.SuitPowerItems.tick(player);
        PymColony.tick(player);
        SuitStates.tick(player);
        SuitPassives.tick(player);
        HeroBeams.tick(player);
        HealingFactor.tick(player);
        HeroPower hero = HeroPowers.activeHero(player);
        if (hero != null) {
            if (player.tickCount % 20 == 0) {
                HeroToggles.ensureAbilities(player, hero);
            }
            hero.hooks().tick(player);
        }
    }

    private static void onAnyPlayerTick(PlayerTickEvent.Post event) {
        HulkPower.tickMovement(event.getEntity());
        ColossusPower.tickMovement(event.getEntity());
        KittyPower.tickMovement(event.getEntity());
        ThingPower.tickMovement(event.getEntity());
        MrFantasticPower.tickMovement(event.getEntity());
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        HeroShockwaves.tick();
        HulkRampage.tickServer();
        JubileePower.tickServer(event.getServer());
        GambitPower.tickServer(event.getServer());
        RoguePower.tickServer(event.getServer());
    }

    private static void onLevelTickStart(LevelTickEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level) {
            StormZones.startTick(level);
        }
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            TempBlocks.tick(level);
            HeroGrip.tickThrown(level);
            HeroBlockLift.tickThrown(level);
            ScarletWitchPower.tickLevel(level);
            StormZones.endTick();
            StormZones.tick(level);
            HeroStun.tick(level);
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StormZones.syncTo(player);
            HeroPowers.syncStats(player);
            SuitAbilityTracker.sync(player);
            KittyPower.onLogin(player);
            MartianPower.clearStale(player);
            SonicPower.clearStale(player);
            IcemanPower.clearStale(player);
            BinaryPower.clearStale(player);
            ProfessorXPower.clearStale(player);
            HeroPowers.pruneStale(player);
        }
    }

    private static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HeroGrip.clear(player);
            AtlanteanPower.leave(player);
            StormZones.syncTo(player);
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HeroBeams.stopAll(player);
            HeroAbilities.clearDash(player);
            HumanTorchPower.clear(player);
            MartianPower.releaseThralls(player);
            AtlanteanPower.leave(player);
            ThingPower.clear(player);
            StormPower.clear(player);
            ReedShapes.clear(player);
            HeroGrip.clear(player);
            HeroBlockLift.drop(player);
            HeroGrapple.clear(player);
            DaredevilPower.dropClub(player);
            DaredevilPower.dropProp(player);
            GambitPower.clear(player);
            JubileePower.clear(player);
            RogueKit.clear(player);
        }
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MartianPower.clearStale(player);
            HeroPowers.syncStats(player);
            SuitAbilityTracker.sync(player);
        }
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (HealingFactor.blocksDamage(event)) {
            event.setCanceled(true);
            return;
        }
        JubileePower.onAnyDamage(event);
        if (event.isCanceled()) {
            return;
        }
        KittyPower.onDealDamage(event);
        if (event.isCanceled()) {
            return;
        }
        ScarletWitchPower.onAnyDamage(event);
        KittyPower.onAnyDamage(event);
        if (event.isCanceled()) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer faller && event.getSource().is(DamageTypeTags.IS_FALL) && HeroGrapple.protectsFall(faller)) {
            event.setCanceled(true);
            return;
        }
        ColossusPower.onAnyDamage(event);
        if (event.isCanceled()) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer target) {
            HeroPower hero = HeroPowers.activeHero(target);
            if (hero != null) {
                hero.hooks().incomingDamage(target, event);
                if (event.isCanceled()) {
                    return;
                }
            }
        }
        if (event.getSource().is(DamageTypes.PLAYER_ATTACK)
                && !HeroAbilities.isAbilityDamage()
                && event.getSource().getEntity() instanceof ServerPlayer player
                && event.getSource().getDirectEntity() == player
                && player.getMainHandItem().isEmpty()) {
            double bonus = HeroPowers.unarmedBonus(player);
            if (bonus > 0.0D) {
                event.setAmount(event.getAmount() + (float) bonus);
            }
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && attacker != event.getEntity()) {
            HeroPower hero = HeroPowers.activeHero(attacker);
            if (hero != null) {
                hero.hooks().outgoingDamage(attacker, event);
            }
        }
    }

    private static void onJoinLevel(EntityJoinLevelEvent event) {
        HeroStun.onJoin(event);
        if (!event.getLevel().isClientSide()) {
            HeroGrip.onJoin(event.getEntity());
        }
        DaredevilPower.onJoin(event);
        JubileePower.onJoin(event);
        GambitPower.onJoin(event);
    }

    private static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player) {
            HeroPower hero = HeroPowers.activeHero(player);
            if (hero != null) {
                hero.hooks().jump(player);
            }
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HeroPower hero = HeroPowers.activeHero(player);
            if (hero != null) {
                hero.hooks().death(player, event);
            }
        }
        DeadpoolPower.onAnyDeath(event);
    }
}
