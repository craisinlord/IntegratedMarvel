package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.craisinlord.integrated_superheroes.compat.ModCompat;
import com.craisinlord.integrated_superheroes.compat.ScorchedGunsTurret;
import com.craisinlord.integrated_superheroes.hero.HeroPowers;
import com.craisinlord.integrated_superheroes.hero.IronManSuits;
import com.craisinlord.integrated_superheroes.hero.ServerState;
import com.craisinlord.integrated_superheroes.villain.VillainWorld;
import com.stxllarplanes.marvellegacy.data.PlayerData;
import com.stxllarplanes.marvellegacy.power.Power;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.tintankgames.marvel.attachment.EntityHolder;
import net.tintankgames.marvel.attachment.MarvelAttachmentTypes;
import net.tintankgames.marvel.core.components.MarvelDataComponents;
import net.tintankgames.marvel.sounds.MarvelSoundEvents;
import net.tintankgames.marvel.world.item.EnergySuitItem;
import net.tintankgames.marvel.world.item.MarvelItems;
import net.tintankgames.marvel.world.item.MiningDrillItem;
import net.tintankgames.marvel.world.item.ShoulderTurretItem;
import net.tintankgames.marvel.world.item.SummonableIronManSuitItem;
import net.tintankgames.marvel.world.item.component.SuitPartItem;
import net.tintankgames.marvel.world.item.component.SuitParts;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class SuitPowerItems {
    public static final String REPULSOR = "suit_repulsor";
    public static final String UNIBEAM = "suit_unibeam";
    public static final String FLAMETHROWER = "suit_flamethrower";
    public static final String SHOULDER_TURRET = "suit_shoulder_turret";
    public static final String MINING_DRILL = "suit_mining_drill";
    public static final String CENTURION_BLADE = "suit_centurion_blade";
    public static final String RESCUE_CLAWS = "suit_rescue_claws";
    public static final String SHRINK = "suit_shrink";
    public static final String GROW = "suit_grow";
    public static final String STING = "suit_sting";

    private static final String TOOL_TAG = "integrated_superheroes_suit_tool";
    private static final String DRILL = "drill";
    private static final String BLADE = "blade";
    private static final int REPULSOR_CHARGE_TICKS = 6;
    private static final int UNIBEAM_CHARGE_TICKS = 20;
    private static final int MAX_HOLD_TICKS = 600;
    private static final int TURRET_ARROW_SPACING = 5;
    private static final float REPULSOR_ENERGY = 0.5F;
    private static final float UNIBEAM_ENERGY = 7.5F;
    private static final float TURRET_ENERGY = 0.2F;
    private static final double TOGGLE_COOLDOWN = 0.5D;
    private static final double GRAB_SIZE = 2.5D;
    private static final ResourceLocation BLADE_MODIFIER = IntegratedSuperheroes.id("suit_centurion_blade");
    private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
    private static final Map<UUID, Held> HELD = ServerState.map(new HashMap<>());
    private static boolean registered;
    private static boolean drilling;

    private record Entry(String name, String displayName, Supplier<Item> item) {
    }

    private static final class Held {
        private final String name;
        private int ticks;

        private Held(String name) {
            this.name = name;
        }
    }

    static {
        entry(REPULSOR, "Repulsor", MarvelItems.REPULSOR::get);
        entry(UNIBEAM, "Unibeam", MarvelItems.UNIBEAM::get);
        entry(FLAMETHROWER, "Flamethrower", MarvelItems.FLAMETHROWER::get);
        entry(SHOULDER_TURRET, "Shoulder Turret", MarvelItems.SHOULDER_TURRET::get);
        entry(MINING_DRILL, "Mining Drill", MarvelItems.MINING_DRILL::get);
        entry(CENTURION_BLADE, "Centurion Blade", MarvelItems.CENTURION_BLADE::get);
        entry(RESCUE_CLAWS, "Rescue Claws", MarvelItems.DISASTER_RESCUE_CLAWS::get);
        entry(SHRINK, "Shrink", MarvelItems.SHRINK::get);
        entry(GROW, "Grow", MarvelItems.GROW::get);
        entry(STING, "Sting", MarvelItems.STING::get);
    }

    private SuitPowerItems() {
    }

    private static void entry(String name, String displayName, Supplier<Item> item) {
        ENTRIES.put(name, new Entry(name, displayName, item));
    }

    public static void registerEvents() {
        if (registered) {
            return;
        }
        registered = true;
        NeoForge.EVENT_BUS.addListener(SuitPowerItems::onBreakSpeed);
        NeoForge.EVENT_BUS.addListener(SuitPowerItems::onHarvestCheck);
        NeoForge.EVENT_BUS.addListener(SuitPowerItems::onBreak);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> HELD.remove(event.getEntity().getUUID()));
    }

    public static boolean enabled() {
        return IronManSuits.isLoaded() && SuitAbilityConfig.POWER_ITEM_KEYS.get();
    }

    public static boolean isPowerItem(String name) {
        return name != null && ENTRIES.containsKey(name);
    }

    public static Map<String, String> names() {
        Map<String, String> names = new LinkedHashMap<>();
        ENTRIES.values().forEach(entry -> names.put(entry.name(), entry.displayName()));
        return names;
    }

    public static boolean blocks(ItemStack stack) {
        if (stack.isEmpty() || !enabled()) {
            return false;
        }
        for (Entry entry : ENTRIES.values()) {
            if (stack.is(entry.item().get())) {
                return true;
            }
        }
        return false;
    }

    public static Map<String, String> loadout(Player player) {
        Map<String, String> wanted = new LinkedHashMap<>();
        if (player.isSpectator() || !enabled()) {
            return wanted;
        }
        for (Entry entry : ENTRIES.values()) {
            if (grants(player, entry.item().get())) {
                wanted.put(entry.name(), entry.displayName());
            }
        }
        return wanted;
    }

    static boolean grants(Player player, Item item) {
        boolean all = true;
        for (EquipmentSlot slot : ARMOR) {
            if (!player.getItemBySlot(slot).getOrDefault(MarvelDataComponents.POWER_ITEMS, List.of()).contains(item)) {
                all = false;
                break;
            }
        }
        if (all) {
            return true;
        }
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof SummonableIronManSuitItem suit)) {
                continue;
            }
            List<Boolean> parts = stack.getOrDefault(MarvelDataComponents.SUIT_PARTS, SuitParts.defaultParts(suit.getType(), true)).parts();
            for (SuitPartItem part : suit.partPowerItems) {
                if (part.piece() == suit.getType() && part.stack().is(item) && part.part() < parts.size() && parts.get(part.part())) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean handle(ServerPlayer player, String name, int slot, String inputType) {
        Entry entry = ENTRIES.get(name);
        if (entry == null) {
            return false;
        }
        if ("release".equals(inputType)) {
            Held held = HELD.get(player.getUUID());
            if (held != null && held.name.equals(name)) {
                HELD.remove(player.getUUID());
            }
            return true;
        }
        if (!"press".equals(inputType) || !enabled() || !grants(player, entry.item().get())) {
            return true;
        }
        PlayerData data = HeroPowers.data(player);
        if (slot < 0 || slot >= data.getActivePowers().size()) {
            return true;
        }
        Power slotPower = data.getActivePower(slot);
        if (slotPower == null || !name.equals(slotPower.getName()) || slotPower.getCooldown() > 0.0D) {
            return true;
        }
        double cooldown = press(player, name, entry.item().get());
        if (cooldown > 0.0D) {
            slotPower.setCooldown(cooldown);
            PlayerData.sync(player);
        }
        return true;
    }

    private static double press(ServerPlayer player, String name, Item item) {
        ServerLevel level = player.serverLevel();
        return switch (name) {
            case REPULSOR -> repulsor(player, level, item);
            case UNIBEAM -> unibeam(player, level, item);
            case FLAMETHROWER, SHOULDER_TURRET -> hold(player, name);
            case MINING_DRILL -> toggleTool(player, DRILL, "Mining Drill");
            case CENTURION_BLADE -> toggleTool(player, BLADE, "Centurion Blade");
            case RESCUE_CLAWS -> grab(player);
            case SHRINK, GROW -> use(player, level, item, 1.0D);
            case STING -> use(player, level, item, 0.75D);
            default -> 0.0D;
        };
    }

    private static boolean powered(ServerPlayer player, float energy) {
        if (player.isCreative() || EnergySuitItem.getEnergy(player.getItemBySlot(EquipmentSlot.CHEST)) >= energy) {
            return true;
        }
        player.displayClientMessage(Component.literal("Insufficient suit power").withStyle(ChatFormatting.RED), true);
        return false;
    }

    private static double repulsor(ServerPlayer player, ServerLevel level, Item item) {
        if (!powered(player, REPULSOR_ENERGY)) {
            return 0.0D;
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), MarvelSoundEvents.IRON_MAN_REPULSOR_CHARGE.get(), SoundSource.PLAYERS);
        VillainWorld.later(level, REPULSOR_CHARGE_TICKS, () -> {
            if (player.isAlive() && grants(player, item)) {
                item.releaseUsing(new ItemStack(item), level, player, 0);
            }
        });
        IronManSuits.Stats stats = IronManSuits.forWearer(player);
        return stats == null ? 0.75D : stats.repulsorCooldownTicks().get() / 20.0D;
    }

    private static double unibeam(ServerPlayer player, ServerLevel level, Item item) {
        if (!powered(player, UNIBEAM_ENERGY)) {
            return 0.0D;
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), MarvelSoundEvents.IRON_MAN_UNIBEAM_CHARGE.get(), SoundSource.PLAYERS);
        VillainWorld.later(level, UNIBEAM_CHARGE_TICKS, () -> {
            if (player.isAlive() && grants(player, item)) {
                ItemStack stack = new ItemStack(item);
                item.releaseUsing(stack, level, player, item.getUseDuration(stack, player) - UNIBEAM_CHARGE_TICKS);
            }
        });
        return SuitAbilityConfig.UNIBEAM_COOLDOWN.get();
    }

    private static double hold(ServerPlayer player, String name) {
        Held held = HELD.get(player.getUUID());
        if (held != null && held.name.equals(name)) {
            HELD.remove(player.getUUID());
            return 0.0D;
        }
        if (SHOULDER_TURRET.equals(name) && !powered(player, TURRET_ENERGY)) {
            return 0.0D;
        }
        HELD.put(player.getUUID(), new Held(name));
        return 0.0D;
    }

    private static double use(ServerPlayer player, ServerLevel level, Item item, double cooldown) {
        item.use(level, player, InteractionHand.MAIN_HAND);
        return cooldown;
    }

    private static double toggleTool(ServerPlayer player, String tool, String label) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        boolean on = !tool.equals(tool(chest));
        CustomData.update(DataComponents.CUSTOM_DATA, chest, tag -> {
            if (on) {
                tag.putString(TOOL_TAG, tool);
            } else {
                tag.remove(TOOL_TAG);
            }
        });
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                on ? SoundEvents.ARMOR_EQUIP_NETHERITE.value() : SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 1.2F);
        player.displayClientMessage(Component.literal(label + (on ? " out" : " stowed")).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY), true);
        return TOGGLE_COOLDOWN;
    }

    private static String tool(ItemStack chest) {
        CustomData data = chest.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getString(TOOL_TAG);
    }

    private static boolean toolActive(Player player, String tool, Item item) {
        return player.getMainHandItem().isEmpty() && tool.equals(tool(player.getItemBySlot(EquipmentSlot.CHEST))) && enabled() && grants(player, item);
    }

    private static double grab(ServerPlayer player) {
        EntityHolder<Entity> holder = player.getData(MarvelAttachmentTypes.HELD_ENTITY);
        if (holder.entity != null) {
            holder.entity = null;
            return TOGGLE_COOLDOWN;
        }
        double range = SuitAbilityConfig.RESCUE_GRAB_RANGE.get();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(range));
        HitResult block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        AABB box = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, box,
                entity -> (entity instanceof Mob || entity instanceof Player) && entity != player && !entity.isSpectator()
                        && entity.getBoundingBox().getSize() <= GRAB_SIZE, eye.distanceToSqr(end));
        if (hit == null) {
            return 0.0D;
        }
        holder.entity = hit.getEntity();
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS);
        return TOGGLE_COOLDOWN;
    }

    public static void tick(ServerPlayer player) {
        Held held = HELD.get(player.getUUID());
        if (held != null) {
            tickHeld(player, held);
        }
        tickBlade(player);
        if (player.tickCount % 20 == 0 && enabled()) {
            strip(player);
            Item claws = MarvelItems.DISASTER_RESCUE_CLAWS.get();
            EntityHolder<Entity> holder = player.getData(MarvelAttachmentTypes.HELD_ENTITY);
            if (holder.entity != null && (!holder.entity.isAlive() || !grants(player, claws))) {
                holder.entity = null;
            }
        }
    }

    private static void tickHeld(ServerPlayer player, Held held) {
        Entry entry = ENTRIES.get(held.name);
        if (entry == null || !player.isAlive() || held.ticks >= MAX_HOLD_TICKS || !grants(player, entry.item().get())) {
            HELD.remove(player.getUUID());
            return;
        }
        Item item = entry.item().get();
        ItemStack stack = new ItemStack(item);
        boolean keep = FLAMETHROWER.equals(held.name) ? flame(player, item, stack, held.ticks) : turret(player, item, stack, held.ticks);
        held.ticks++;
        if (!keep) {
            HELD.remove(player.getUUID());
        }
    }

    private static boolean flame(ServerPlayer player, Item item, ItemStack stack, int ticks) {
        if (player.isInWater()) {
            return false;
        }
        item.onUseTick(player.level(), player, stack, item.getUseDuration(stack, player) - ticks);
        return true;
    }

    private static boolean turret(ServerPlayer player, Item item, ItemStack stack, int ticks) {
        if (!(item instanceof ShoulderTurretItem turret)) {
            return false;
        }
        if (!player.isCreative() && EnergySuitItem.getEnergy(player.getItemBySlot(EquipmentSlot.CHEST)) < TURRET_ENERGY) {
            return false;
        }
        ItemStack ammo = player.getProjectile(stack);
        if (ammo.isEmpty()) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS);
            return false;
        }
        if (ModCompat.SCORCHED_GUNS && ScorchedGunsTurret.isGunAmmo(ammo)) {
            if (ScorchedGunsTurret.fireHeld(player, stack, ammo.getItem())) {
                return true;
            }
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS);
            return false;
        }
        if (ticks % TURRET_ARROW_SPACING == 0) {
            turret.releaseUsing(stack, player.level(), player, 0);
        }
        return true;
    }

    private static void strip(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        boolean changed = false;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (blocks(inventory.getItem(i))) {
                inventory.setItem(i, ItemStack.EMPTY);
                changed = true;
            }
        }
        if (blocks(player.containerMenu.getCarried())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
            changed = true;
        }
        if (changed) {
            player.containerMenu.broadcastChanges();
        }
    }

    private static void tickBlade(ServerPlayer player) {
        Item blade = MarvelItems.CENTURION_BLADE.get();
        boolean active = toolActive(player, BLADE, blade);
        ItemAttributeModifiers modifiers = new ItemStack(blade).getAttributeModifiers();
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (!entry.slot().test(EquipmentSlot.MAINHAND)) {
                continue;
            }
            AttributeInstance instance = player.getAttribute(entry.attribute());
            if (instance == null) {
                continue;
            }
            ResourceLocation id = BLADE_MODIFIER.withSuffix("_" + entry.attribute().unwrapKey().map(key -> key.location().getPath()).orElse("stat"));
            boolean has = instance.hasModifier(id);
            if (active && !has) {
                instance.addTransientModifier(new AttributeModifier(id, entry.modifier().amount(), entry.modifier().operation()));
            } else if (!active && has) {
                instance.removeModifier(id);
            }
        }
    }

    private static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Item item = MarvelItems.MINING_DRILL.get();
        if (!(item instanceof MiningDrillItem drill) || !toolActive(event.getEntity(), DRILL, item)) {
            return;
        }
        ItemStack stack = new ItemStack(drill);
        BlockState state = event.getState();
        if (drill.isCorrectToolForDrops(stack, state)) {
            event.setNewSpeed(event.getNewSpeed() * drill.getDestroySpeed(stack, state));
        }
    }

    private static void onHarvestCheck(PlayerEvent.HarvestCheck event) {
        Item item = MarvelItems.MINING_DRILL.get();
        if (!event.canHarvest() && toolActive(event.getEntity(), DRILL, item) && item.isCorrectToolForDrops(new ItemStack(item), event.getTargetBlock())) {
            event.setCanHarvest(true);
        }
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        Item item = MarvelItems.MINING_DRILL.get();
        if (drilling || !(event.getPlayer() instanceof ServerPlayer player) || !(event.getLevel() instanceof Level level)
                || player.isShiftKeyDown() || !toolActive(player, DRILL, item)) {
            return;
        }
        BlockPos pos = event.getPos();
        drilling = true;
        try {
            item.mineBlock(new ItemStack(item), level, event.getState(), pos, player);
        } finally {
            drilling = false;
        }
    }
}
