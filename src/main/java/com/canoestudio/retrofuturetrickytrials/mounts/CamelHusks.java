package com.canoestudio.retrofuturetrickytrials.mounts;

import com.canoestudio.retrofuturetrailsandtales.camel.CamelContent;
import com.canoestudio.retrofuturetrailsandtales.camel.EntityCamel;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.trial.TileEntityTrialSpawner;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityHusk;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;

/**
 * The camel husk's registration, spawning and rider's drop (1.21.11). Trails &amp; Tales Backport owns camels, so this
 * class names its classes and loads only while it is installed: every call goes through {@link MountsContent#camelHusks},
 * and it is put on the event bus by hand.
 *
 * <p>Camel husks have no spawn of their own. 1.21.11's {@code Husk.finalizeSpawn}: a husk that spawns naturally, with room
 * for a camel, brings one a tenth of the time, rides it with an iron spear, and a parched sits behind. (Its group data
 * was meant to allow one try a group, but every husk makes a new one, so every husk tries.)
 */
public final class CamelHusks {

    static final float CHANCE = 0.1F;
    /** 1.21.11's {@code CamelHusk.chargeSpeedModifier}. */
    static final float CHARGE_SPEED = 4.0F;
    static final int EGG_PRIMARY = 0x383127;
    static final int EGG_SECONDARY = 0x544937;

    static final String[] SOUNDS = {"ambient", "dash", "dash_ready", "death", "eat", "hurt", "saddle", "sit", "stand", "step", "step_sand"};

    /** Forge entity data: natural spawning let this husk through ({@code CheckSpawn}). */
    static final String CHECKED = RetroFutureTrickyTrials.MOD_ID + ":checked";
    /** Forge entity data: a naturally spawned husk that has yet to try for a camel husk, on its first tick. */
    static final String TRY = RetroFutureTrickyTrials.MOD_ID + ":camel_husk_try";

    private CamelHusks() {
    }

    /** @return whether the installed Trails &amp; Tales has camels on, and is new enough to build this mob on */
    static boolean supported() {
        if (!CamelContent.enabled()) {
            return false;
        }
        try {
            EntityCamel.class.getMethod("isMobControlled");
            return true;
        } catch (NoSuchMethodException e) {
            RetroFutureTrickyTrials.LOGGER.warn("No camel husks: they need a newer Trails & Tales Backport.");
            return false;
        }
    }

    static void registerSoundsAndLoot() {
        for (String sound : SOUNDS) {
            Content.sound("entity.camel_husk." + sound);
        }
        LootTableList.register(EntityCamelHusk.LOOT);
    }

    static EntityEntry entry() {
        com.canoestudio.retrofuturetrickytrials.spear.SpearAttacks.setChargeSpeed(EntityCamelHusk.class, CHARGE_SPEED);
        return EntityEntryBuilder.create()
                .entity(EntityCamelHusk.class)
                .id(Content.id("camel_husk"), MountsContent.CAMEL_HUSK_ID)
                .name(RetroFutureTrickyTrials.MOD_ID + ".camel_husk")
                .tracker(80, 3, true)
                .egg(EGG_PRIMARY, EGG_SECONDARY)
                .build();
    }

    // ------------------------------------------------------------------ spawning

    /** Only natural spawning asks {@code CheckSpawn} without a spawner (see {@link ZombieHorses#onSpecialSpawn}). */
    @SubscribeEvent
    public static void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getEntityLiving() instanceof EntityHusk && !event.isSpawner() && MountsContent.camelHuskSpawnOn()) {
            event.getEntityLiving().getEntityData().setBoolean(CHECKED, true);
        }
    }

    @SubscribeEvent
    public static void onSpecialSpawn(LivingSpawnEvent.SpecialSpawn event) {
        if (!(event.getEntityLiving() instanceof EntityHusk)) {
            return;
        }
        NBTTagCompound data = event.getEntityLiving().getEntityData();
        boolean checked = data.getBoolean(CHECKED);
        data.removeTag(CHECKED);
        if (checked && event.getSpawner() == null && !TileEntityTrialSpawner.spawning()) {
            data.setBoolean(TRY, true);
        }
    }

    /** The first tick, when the husk and its own gear are in the world for sure. */
    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityHusk) || event.getEntityLiving().world.isRemote) {
            return;
        }
        EntityHusk husk = (EntityHusk) event.getEntityLiving();
        if (husk.getEntityData().getBoolean(TRY)) {
            husk.getEntityData().removeTag(TRY);
            if (husk.isEntityAlive() && hasRoom(husk) && husk.getRNG().nextFloat() < CHANCE) {
                mount(husk);
            }
        }
    }

    /** 1.21.11 checks the camel's box in the middle of the husk's block. */
    static boolean hasRoom(EntityHusk husk) {
        BlockPos pos = new BlockPos(husk);
        double half = 1.7D / 2.0D;
        double x = pos.getX() + 0.5D;
        double z = pos.getZ() + 0.5D;
        return !husk.world.collidesWithAnyBlock(new AxisAlignedBB(x - half, pos.getY(), z - half, x + half, pos.getY() + 2.375D, z + half));
    }

    /** A camel husk under this husk, an iron spear in its hand (when spears exist) and a parched behind it. */
    static EntityCamelHusk mount(EntityHusk husk) {
        World world = husk.world;
        ItemStack spear = MountsContent.ironSpear();
        if (!spear.isEmpty()) {
            husk.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, spear);
        }
        EntityCamelHusk camel = new EntityCamelHusk(world);
        camel.setLocationAndAngles(husk.posX, husk.posY, husk.posZ, husk.rotationYaw, 0.0F);
        camel.onInitialSpawn(world.getDifficultyForLocation(new BlockPos(camel)), null);
        world.spawnEntity(camel);
        husk.startRiding(camel, true);
        EntityParched parched = new EntityParched(world);
        parched.setLocationAndAngles(husk.posX, husk.posY, husk.posZ, husk.rotationYaw, 0.0F);
        parched.onInitialSpawn(world.getDifficultyForLocation(new BlockPos(parched)), null);
        world.spawnEntity(parched);
        parched.startRiding(camel, true);
        return camel;
    }

    // ------------------------------------------------------------------ drops

    /** 1.21.11's {@code entities/husk}: 0-1 rabbit's foot (Looting +0-1) from a husk riding a camel husk. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntityLiving() instanceof EntityHusk) || !(event.getEntityLiving().getRidingEntity() instanceof EntityCamelHusk)) {
            return;
        }
        World world = event.getEntityLiving().world;
        if (!world.getGameRules().getBoolean("doMobLoot")) {
            return;
        }
        java.util.Random r = event.getEntityLiving().getRNG();
        int count = r.nextInt(2) + Math.round(event.getLootingLevel() * r.nextFloat());
        if (count > 0) {
            EntityItem item = new EntityItem(world, event.getEntityLiving().posX, event.getEntityLiving().posY, event.getEntityLiving().posZ,
                    new ItemStack(Items.RABBIT_FOOT, count));
            item.setDefaultPickupDelay();
            event.getDrops().add(item);
        }
    }
}
