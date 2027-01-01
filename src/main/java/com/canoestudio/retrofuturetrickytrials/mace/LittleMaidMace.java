package com.canoestudio.retrofuturetrickytrials.mace;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.common.WindBurst;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

import javax.annotation.Nullable;

/**
 * LittleMaidMob (LittleMaidReengaged, modid {@code lmreengaged}): maids fight with the mace.
 *
 * <ul>
 *   <li><b>Fencer weapon</b> ({@link #install}): the mace goes into the maids' default fencer triggers, as a sword
 *       does. FirisPatch 9.x keeps them in {@code ModeTrigger}'s {@code "Fencer:Sword"} map, 8.0.1 in
 *       {@code TriggerSelect}'s {@code "Sword"} list; a pack's own trigger config still wins.</li>
 *   <li><b>Smash</b> ({@link #beforeMace}, {@link #afterMace}): a maid's hit lands through her avatar with a mob
 *       damage source naming the maid, so {@link MaceEvents#onHurt} already smashes when she really falls. Maids
 *       do not jump, so a hit also smashes at {@code smashChance} percent, as if from {@code smashHeight} blocks.
 *       The sound, the dust, the knockback around the target and Wind Burst follow, as {@link ItemMace#hitEntity}
 *       does for a player, except that they never reach her master, other maids or anything she counts a friend.</li>
 * </ul>
 *
 * <p>Reflection and vanilla types only, registered only when LittleMaidReengaged is loaded; nothing here is client
 * code.
 */
public final class LittleMaidMace {

    public static final String MOD_ID = "lmreengaged";

    private static final String[] MAID_CLASSES = {
            "net.blacklab.lmr.entity.littlemaid.EntityLittleMaid", // FirisPatch 9.x
            "net.blacklab.lmr.entity.EntityLittleMaid"             // 8.0.1
    };

    private static Class<?> maidClass;
    @Nullable
    private static Method iff;
    @Nullable
    private static Field avatarField;

    /** Maids whose current hit smashes, and whether the fall was made up. */
    private static final Map<EntityLivingBase, Boolean> SMASHING = new WeakHashMap<EntityLivingBase, Boolean>();

    /** The file category; the same keys the earlier {@code @Config} fields wrote, so their values carry over. */
    static final String CATEGORY = "mace" + Configuration.CATEGORY_SPLITTER + "littlemaid";

    /** {@code mace.littlemaid.enabled}: fencer maids take the mace. Read at load complete. */
    public static boolean enabled = true;
    /** {@code mace.littlemaid.smashChance}: percent of a maid's mace hits that smash. */
    public static int smashChance = 25;
    /** {@code mace.littlemaid.smashHeight}: the fall, in blocks, a chance smash hits as. */
    public static double smashHeight = 3.0;

    private LittleMaidMace() {
    }

    /**
     * Load complete: reads the settings, then, with LittleMaidReengaged installed, joins the mace to its triggers.
     *
     * <p>The settings live in retrofuturetrickytrials.cfg but not in {@code ModConfig}: a compat for one mod that few
     * packs use stays off RetroFutureCore's settings screen (which lists {@code @Config} fields) and is edited in the
     * file only. They are kept in Forge's own Configuration for the file, so its saves keep them.
     */
    public static void install() {
        readConfig();
        if (!ModIds.loaded(MOD_ID) || MaceContent.mace == null || !enabled) {
            return;
        }
        for (String name : MAID_CLASSES) {
            try {
                maidClass = Class.forName(name, false, LittleMaidMace.class.getClassLoader());
                break;
            } catch (ClassNotFoundException ignored) {
                // the other layout
            }
        }
        if (maidClass == null) {
            RetroFutureTrickyTrials.LOGGER.warn("LittleMaidReengaged: no maid class found; the mace stays a player's weapon.");
            return;
        }
        try {
            iff = maidClass.getMethod("getIFF", Entity.class);
        } catch (NoSuchMethodException e) {
            iff = null;
        }
        try {
            avatarField = maidClass.getField("maidAvatar");
        } catch (NoSuchFieldException e) {
            avatarField = null;
        }
        String trigger;
        try {
            trigger = addFencerTrigger(MaceContent.mace);
        } catch (ReflectiveOperationException | RuntimeException e) {
            trigger = null;
            RetroFutureTrickyTrials.LOGGER.warn("LittleMaidReengaged: could not add the mace to the maids' fencer triggers; "
                    + "add retrofuturecore:mace to its sword triggers in its config instead.", e);
        }
        if (trigger != null) {
            RetroFutureTrickyTrials.LOGGER.info("LittleMaidReengaged: fencer maids take the mace ({}).", trigger);
        }
        MinecraftForge.EVENT_BUS.register(new LittleMaidMace.Events());
    }

    static void readConfig() {
        Configuration cfg = forgeConfiguration();
        if (cfg == null) {
            RetroFutureTrickyTrials.LOGGER.warn("LittleMaidMob compat: retrofuturecore.cfg not found through Forge; using the defaults.");
            return;
        }
        ConfigCategory cat = cfg.getCategory(CATEGORY);
        cat.setComment("LittleMaidMob (LittleMaidReengaged) compat. Does nothing without it installed. Edited in this file only.");
        Property p = cfg.get(CATEGORY, "enabled", true, "Fencer maids take the mace as a sword. Needs a restart.");
        p.setRequiresMcRestart(true);
        enabled = p.getBoolean();
        p = cfg.get(CATEGORY, "smashChance", 25, "Maids do not jump, so a maid's mace hit smashes this often, in percent.\n"
                + "A maid that really falls more than 1.5 blocks always smashes, as a player does. Needs a restart.", 0, 100);
        smashChance = Math.max(0, Math.min(100, p.getInt()));
        p = cfg.get(CATEGORY, "smashHeight", 3.0, "The fall a maid's chance smash hits as, in blocks. 3 adds 12 damage, 8 adds 22.\n"
                + "Density adds 0.5 per block per level, as for a player. Needs a restart.", 2.0, 64.0);
        smashHeight = Math.max(2.0, Math.min(64.0, p.getDouble()));
        // Always: Forge reloads the file without its comments and writes it again at start, so ours go back in here.
        cfg.save();
    }

    /** Forge's own Configuration for this mod's {@code @Config} file (package-private in ConfigManager). */
    @Nullable
    private static Configuration forgeConfiguration() {
        try {
            Method m = ConfigManager.class.getDeclaredMethod("getConfiguration", String.class, String.class);
            m.setAccessible(true);
            return (Configuration) m.invoke(null, RetroFutureTrickyTrials.MOD_ID, RetroFutureTrickyTrials.MOD_ID);
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.warn("LittleMaidMob compat: cannot reach Forge's configuration", e);
            return null;
        }
    }

    /** @return which trigger list took the mace, or one that already had it */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static String addFencerTrigger(Item item) throws ReflectiveOperationException {
        Class<?> modeTrigger;
        try {
            modeTrigger = Class.forName("net.blacklab.lmr.entity.littlemaid.trigger.ModeTrigger");
        } catch (ClassNotFoundException e) {
            modeTrigger = null;
        }
        if (modeTrigger != null) {
            // FirisPatch: each maid copies the defaults, then puts her saved changes on top.
            Field defaults = modeTrigger.getDeclaredField("defaultTrigger");
            defaults.setAccessible(true);
            Method map = modeTrigger.getDeclaredMethod("getTriggerMap", String.class);
            map.setAccessible(true);
            Map<Item, Object> triggers = (Map<Item, Object>) map.invoke(defaults.get(null), "Fencer:Sword");
            if (!triggers.containsKey(item)) {
                Class<? extends Enum> status = (Class<? extends Enum>) Class.forName(modeTrigger.getName() + "$Status");
                triggers.put(item, Enum.valueOf(status, "TRIGGER"));
            }
            return "Fencer:Sword";
        }
        // 8.0.1: a null master is the default list; each master's map shares the default lists.
        Class<?> select = Class.forName("net.blacklab.lmr.util.TriggerSelect");
        List<Item> list = (List<Item>) select.getMethod("getuserTriggerList", java.util.UUID.class, String.class)
                .invoke(null, null, "Sword");
        if (!list.contains(item)) {
            list.add(item);
        }
        return "Sword";
    }

    static boolean isMaid(@Nullable Entity e) {
        return e != null && maidClass != null && maidClass.isInstance(e);
    }

    private static boolean iffFailureLogged;

    /** Her master, other maids, her master's pets, and whatever her own friend-or-foe check calls a friend. */
    static boolean isFriend(EntityLivingBase maid, Entity e) {
        if (e == maid) {
            return false;
        }
        EntityLivingBase master = maid instanceof EntityTameable ? ((EntityTameable) maid).getOwner() : null;
        if (e == master || isMaid(e)) {
            return true;
        }
        if (master != null && e instanceof EntityTameable && ((EntityTameable) e).getOwner() == master) {
            return true;
        }
        if (iff != null) {
            try {
                return (Boolean) iff.invoke(maid, e);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                // Fail safe: with her own check broken, only a hostile mob is fair game for a smash.
                if (!iffFailureLogged) {
                    iffFailureLogged = true;
                    RetroFutureTrickyTrials.LOGGER.warn("LittleMaidReengaged: the maid's friend-or-foe check failed; a mace smash "
                            + "now spares everything but hostile mobs.", ex);
                }
                return !(e instanceof net.minecraft.entity.monster.IMob);
            }
        }
        return false;
    }

    /** Event handlers, registered only with LittleMaidReengaged loaded. */
    public static final class Events {

        /** Before {@link MaceEvents#onHurt} (HIGH): a chance smash makes up the fall it reads. */
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void beforeMace(LivingHurtEvent event) {
            Entity direct = event.getSource().getImmediateSource();
            if (!isMaid(direct) || direct != event.getSource().getTrueSource() || direct.world.isRemote
                    || event.getSource().isProjectile() || event.getSource().isExplosion()) {
                return;
            }
            EntityLivingBase maid = (EntityLivingBase) direct;
            if (!(maid.getHeldItemMainhand().getItem() instanceof ItemMace) || isFriend(maid, event.getEntityLiving())) {
                return;
            }
            // The avatar's own fall never counts: ItemMace.hitEntity would smash for it, knocking back her friends.
            Entity avatar = avatar(maid);
            if (avatar != null) {
                avatar.fallDistance = 0.0F;
            }
            boolean made = false;
            if (!ItemMace.canSmash(maid)) {
                int chance = smashChance;
                if (chance <= 0 || maid.getRNG().nextInt(100) >= chance) {
                    return;
                }
                maid.fallDistance = (float) Math.max(smashHeight, ItemMace.SMASH_FALL + 0.01);
                made = true;
            }
            synchronized (SMASHING) {
                SMASHING.put(maid, made);
            }
        }

        /** After every other handler: the smash's sound, dust, knockback and Wind Burst, and the fall ends. */
        @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
        public void afterMace(LivingHurtEvent event) {
            Entity direct = event.getSource().getImmediateSource();
            if (!isMaid(direct)) {
                return;
            }
            EntityLivingBase maid = (EntityLivingBase) direct;
            Boolean made;
            synchronized (SMASHING) {
                made = SMASHING.remove(maid);
            }
            if (made == null) {
                return;
            }
            float fall = maid.fallDistance;
            maid.fallDistance = 0.0F;
            if (!made) {
                maid.motionY = 0.01;
                maid.velocityChanged = true;
            }
            if (event.isCanceled() || event.getAmount() <= 0.0F) {
                return;
            }
            smash(maid, event.getEntityLiving(), maid.getHeldItemMainhand(), fall);
        }
    }

    @Nullable
    static Entity avatar(EntityLivingBase maid) {
        if (avatarField == null) {
            return null;
        }
        try {
            Object a = avatarField.get(maid);
            return a instanceof Entity ? (Entity) a : null;
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    /** {@link ItemMace#hitEntity}'s effects, for a maid. */
    static void smash(final EntityLivingBase maid, EntityLivingBase target, ItemStack mace, float fall) {
        World world = maid.world;
        SoundEvent sound = target.onGround ? Content.sound(fall > 5.0F ? "item.mace.smash_ground_heavy" : "item.mace.smash_ground")
                : Content.sound("item.mace.smash_air");
        if (!maid.isSilent()) {
            world.playSound(null, maid.posX, maid.posY, maid.posZ, sound, maid.getSoundCategory(), 1.0F, 1.0F);
        }
        if (target.onGround) {
            BlockPos under = new BlockPos(target.posX, target.posY - 0.2, target.posZ);
            world.playEvent(2001, under, net.minecraft.block.Block.getStateId(world.getBlockState(under)));
        }
        knockback(world, maid, target, fall);

        int windBurst = MaceContent.windBurst == null ? 0 : EnchantmentHelper.getEnchantmentLevel(MaceContent.windBurst, mace);
        if (windBurst > 0) {
            float multiplier = windBurst <= ItemMace.WIND_BURST.length ? ItemMace.WIND_BURST[windBurst - 1] : 1.5F + 0.35F * (windBurst - 1);
            Predicate<Entity> friends = new Predicate<Entity>() {
                @Override
                public boolean test(Entity e) {
                    return e != null && isFriend(maid, e);
                }
            };
            WindBurst.burst(world, null, maid.posX, maid.posY, maid.posZ,
                    new WindBurst.Settings(3.5F, multiplier, true, Content.sound("entity.wind_charge.wind_burst"), false, friends));
        }
    }

    /** {@link ItemMace#knockback}, sparing the maid's friends. */
    static void knockback(World world, EntityLivingBase maid, EntityLivingBase target, float fall) {
        double reach = ItemMace.SMASH_REACH;
        for (EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, target.getEntityBoundingBox().grow(reach))) {
            if (e == maid || e == target || e.isOnSameTeam(maid) || isFriend(maid, e)
                    || e instanceof EntityArmorStand && ((EntityArmorStand) e).hasMarker()
                    || e instanceof EntityPlayer && ((EntityPlayer) e).isSpectator()
                    || e.getDistanceSq(target) > reach * reach) {
                continue;
            }
            Vec3d away = new Vec3d(e.posX - target.posX, e.posY - target.posY, e.posZ - target.posZ);
            double resist = e.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).getAttributeValue();
            double power = (reach - away.length()) * 0.7 * (fall > 5.0F ? 2 : 1) * (1.0 - resist);
            if (power <= 0.0) {
                continue;
            }
            Vec3d push = away.normalize().scale(power);
            e.addVelocity(push.x, 0.7, push.z);
            e.velocityChanged = true;
        }
    }
}
