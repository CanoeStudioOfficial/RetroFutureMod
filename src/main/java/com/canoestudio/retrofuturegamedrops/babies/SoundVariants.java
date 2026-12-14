package com.canoestudio.retrofuturegamedrops.babies;

import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Mod.EventBusSubscriber(modid = RetroFutureGameDrops.MOD_ID)
public final class SoundVariants {

    public static final String KEY = RetroFutureGameDrops.MOD_ID + ":SoundVariant";
    private static final String BRED = RetroFutureGameDrops.MOD_ID + ":Bred";

    static final String[] PIG = {"classic", "mini", "big"};
    static final String[] COW = {"classic", "moody"};
    static final String[] CHICKEN = {"classic", "picky"};
    static final String[] CAT = {"classic", "royal"};

    private static final Set<String> CAT_SOUNDS = new HashSet<String>(Arrays.asList(
            "ambient", "beg_for_food", "death", "eat", "hiss", "hurt", "purr", "purreow", "stray_ambient"));
    private static final Set<String> HORSE_CALLS = new HashSet<String>(Arrays.asList(
            "ambient", "angry", "breathe", "death", "eat", "hurt"));
    private static final Set<String> WOLF_SOUNDS = new HashSet<String>(Arrays.asList(
            "ambient", "death", "growl", "hurt", "pant", "step", "whine"));

    private static boolean eggHatching;

    private SoundVariants() {
    }

    // ------------------------------------------------------------------------------------------
    // Choosing

    static String[] variantsOf(Entity e) {
        if (e instanceof EntityPig) {
            return PIG;
        }
        if (e instanceof EntityCow) {
            return e instanceof EntityMooshroom ? null : COW;
        }
        if (e instanceof EntityChicken) {
            return CHICKEN;
        }
        if (isCat(e)) {
            return CAT;
        }
        return null;
    }

    static boolean isCat(Entity e) {
        return e instanceof EntityOcelot || "com.canoestudio.retrofuturevillageandpillage.cat.EntityCat".equals(e.getClass().getName());
    }

    public static String variant(Entity e) {
        String v = e.getEntityData().getString(KEY);
        return v.isEmpty() ? "classic" : v;
    }

    public static void setVariant(Entity e, String variant) {
        e.getEntityData().setString(KEY, variant);
    }

    @SubscribeEvent
    public static void onBaby(BabyEntitySpawnEvent event) {
        if (BabiesContent.on() && event.getChild() != null) {
            event.getChild().getEntityData().setBoolean(BRED, true);
        }
    }

    @SubscribeEvent
    public static void onEggImpact(ProjectileImpactEvent.Throwable event) {
        if (event.getThrowable() instanceof EntityEgg && !event.getThrowable().world.isRemote) {
            eggHatching = true;
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        eggHatching = false;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        Entity e = event.getEntity();
        if (!BabiesContent.on() || event.getWorld().isRemote || e instanceof EntityItem) {
            return;
        }
        String[] variants = variantsOf(e);
        if (variants == null || e.getEntityData().hasKey(KEY)) {
            return;
        }
        // A mob read from its chunk is already in it when it joins; a new one is added after this event.
        boolean classic = e.addedToChunk || e.getEntityData().getBoolean(BRED) || (eggHatching && e instanceof EntityChicken);
        e.getEntityData().removeTag(BRED);
        setVariant(e, classic ? "classic" : variants[e.world.rand.nextInt(variants.length)]);
    }

    // ------------------------------------------------------------------------------------------
    // Playing

    /**
     * Patch P12's hook, at the head of {@code Entity.playSound}: a mob's own sounds (ambient, hurt, death, steps, eating)
     * reach {@code World.playSound} with no player, so the {@code PlaySoundAtEntityEvent} below never sees the mob.
     */
    public static SoundEvent swap(Entity e, SoundEvent sound) {
        if (sound == null || e == null || !BabiesContent.on()) {
            return sound;
        }
        ResourceLocation id = sound.getRegistryName();
        String ours = id == null ? null : replacement(e, id.getPath());
        SoundEvent swapped = ours == null ? null : BabiesContent.sound(ours);
        return swapped == null ? sound : swapped;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onSound(PlaySoundAtEntityEvent event) {
        if (event.getSound() != null && event.getEntity() != null) {
            event.setSound(swap(event.getEntity(), event.getSound()));
        }
    }

    static String replacement(Entity e, String path) {
        boolean baby = e instanceof EntityAgeable && ((EntityAgeable) e).isChild();
        if (e instanceof EntityPig) {
            return pick(path, "entity.pig.", baby, "baby_pig", variant(e), "ambient", "death", "hurt", "eat");
        }
        if (e instanceof EntityChicken) {
            return pick(path, "entity.chicken.", baby, "baby_chicken", variant(e), "ambient", "death", "hurt");
        }
        if (e instanceof EntityCow && !(e instanceof EntityMooshroom)) {
            // Cows have no baby sounds: a moody calf sounds moody.
            String v = variant(e);
            String name = suffix(path, "entity.cow.");
            return "moody".equals(v) && name != null ? "entity.cow_moody." + name : null;
        }
        if (isCat(e) && (!(e instanceof EntityOcelot) || ((EntityOcelot) e).isTamed())) {
            String name = suffix(path, "entity.cat.");
            if (name == null || !CAT_SOUNDS.contains(name)) {
                return null;
            }
            if (baby) {
                return "entity.baby_cat." + name;
            }
            return "royal".equals(variant(e)) ? "entity.cat_royal." + name : null;
        }
        if (e instanceof EntityWolf && baby) {
            String name = suffix(path, "entity.wolf.");
            return name != null && WOLF_SOUNDS.contains(name) ? "entity.baby_wolf." + name : null;
        }
        if (e instanceof AbstractHorse && baby) {
            String name = suffix(path, "entity.horse.");
            if ("step".equals(name) || "land".equals(name)) {
                return "entity.baby_horse." + name;
            }
            if (e instanceof EntityHorse && name != null && HORSE_CALLS.contains(name)) {
                return "entity.baby_horse." + name;
            }
        }
        return null;
    }

    private static String pick(String path, String prefix, boolean baby, String babySet, String variant, String... calls) {
        String name = suffix(path, prefix);
        if (name == null) {
            return null;
        }
        if (baby) {
            return "entity." + babySet + "." + name;
        }
        if (!"classic".equals(variant) && Arrays.asList(calls).contains(name)) {
            return prefix.substring(0, prefix.length() - 1) + "_" + variant + "." + name;
        }
        return null;
    }

    private static String suffix(String path, String prefix) {
        return path.startsWith(prefix) ? path.substring(prefix.length()) : null;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFeed(PlayerInteractEvent.EntityInteract event) {
        if (!BabiesContent.on() || event.isCanceled() || event.getWorld().isRemote || !(event.getTarget() instanceof EntityPig)) {
            return;
        }
        EntityPig pig = (EntityPig) event.getTarget();
        if (!pig.isBreedingItem(event.getItemStack())) {
            return;
        }
        boolean fed = (pig.getGrowingAge() == 0 && !pig.isInLove()) || (pig.isChild() && !AgeLock.isLocked(pig));
        if (!fed) {
            return;
        }
        String name = pig.isChild() ? "entity.baby_pig.eat"
                : "classic".equals(variant(pig)) ? "entity.pig.eat" : "entity.pig_" + variant(pig) + ".eat";
        SoundEvent sound = BabiesContent.sound(name);
        if (sound != null) {
            pig.world.playSound(null, pig.posX, pig.posY, pig.posZ, sound, SoundCategory.NEUTRAL, 1.0F,
                    (pig.world.rand.nextFloat() - pig.world.rand.nextFloat()) * 0.2F + (pig.isChild() ? 1.5F : 1.0F));
        }
    }
}
