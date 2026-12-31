package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.craisinlord.integrated_superheroes.hero.HeroCaster;
import com.craisinlord.integrated_superheroes.hero.IronManSuits;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.tintankgames.marvel.core.components.MarvelDataComponents;

/** Mark 7 grown from a Poisonous Potato. Registered only with the Poisonous Potato mod. */
public final class PotatoIronManSuit {
    public static final String ID = "poisonous_potato_iron_man";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(IntegratedSuperheroes.MODID);
    private static final int DURABILITY = 40;

    static {
        TagKey<Item> armor = TagKey.create(Registries.ITEM, IntegratedSuperheroes.id(ID + "_armor"));
        for (ArmorItem.Type type : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS}) {
            ITEMS.register(ID + "_" + type.getName(), () -> {
                Item.Properties properties = new Item.Properties().durability(type.getDurability(DURABILITY)).rarity(Rarity.RARE);
                if (type == ArmorItem.Type.HELMET) {
                    properties.component(MarvelDataComponents.HELMET_OPEN, false);
                }
                return new AntarchyIronManSuitItem(ID, armor, type, properties);
            });
        }
    }

    private PotatoIronManSuit() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }

    static void onRepulsorHit(LivingEntity wearer, LivingEntity target) {
        if (ID.equals(IronManSuits.fullSuitId(wearer))) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), wearer);
        }
    }

    static SuitAbility.Result hotPotato(SuitContext context) {
        LivingEntity caster = context.caster();
        ServerLevel level = HeroCaster.level(caster);
        Thrown potato = new Thrown(level, caster, context.damage(SuitAbilityConfig.HOT_POTATO));
        potato.shootFromRotation(caster, caster.getXRot(), caster.getYRot(), 0.0F, 1.8F, 0.5F);
        level.addFreshEntity(potato);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8F, 1.3F);
        return SuitAbility.Result.FIRED;
    }

    private static final class Thrown extends Snowball {
        private final float damage;

        private Thrown(ServerLevel level, LivingEntity caster, float damage) {
            super(level, caster);
            this.damage = damage;
            Item hot = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("reimaginingpotatoes", "hot_potato"));
            setItem(new ItemStack(hot == Items.AIR ? Items.BAKED_POTATO : hot));
        }

        @Override
        protected void onHit(HitResult result) {
            if (!(level() instanceof ServerLevel level)) {
                return;
            }
            Vec3 at = result.getLocation();
            if (getOwner() instanceof LivingEntity owner) {
                double radius = SuitAbilityConfig.HOT_POTATO_RADIUS.get();
                float burn = SuitAbilityConfig.HOT_POTATO_BURN_SECONDS.get().floatValue();
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                        entity -> SuitTargeting.canHit(owner, entity) && entity.getBoundingBox().distanceToSqr(at) <= radius * radius)) {
                    SuitTargeting.hit(owner, target, damage);
                    target.igniteForSeconds(burn);
                }
            }
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()), at.x, at.y, at.z, 16, 0.2D, 0.2D, 0.2D, 0.12D);
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 40, 0.6D, 0.4D, 0.6D, 0.05D);
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.8F);
            discard();
        }
    }
}
