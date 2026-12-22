package com.canoestudio.retrofuturevillageandpillage.raid;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.block.ModSounds;
import com.canoestudio.retrofuturevillageandpillage.illager.EntityPillager;
import com.canoestudio.retrofuturevillageandpillage.migrate.OminousBottles;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.entity.living.PotionEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Everything that drives this mod's own raids from outside them.
 *
 * <ul>
 *   <li>A player with Bad Omen in a village gets Raid Omen for 30 seconds, and the raid starts where
 *       they were when it runs out - current Java's rule. With {@code raids.raidOmen} off it starts
 *       at once, as in 1.14.</li>
 *   <li>Killing a captain - a raider wearing the ominous banner, outside a raid - gives Bad Omen, one
 *       level more than the killer had, up to V, for 100 minutes, as in 1.14. With Tricky Trials
 *       Backport's ominous bottle (1.21, {@link OminousBottles#captainsDropBottles}) a pillager captain
 *       outside a raid drops a bottle of a random level, I to V, instead, and no captain gives Bad Omen;
 *       drinking it gives this mod's Bad Omen.</li>
 *   <li>Raiders saved mid-raid rejoin it as they load, never despawn while in it, and make whoever
 *       kills them a hero of the village.</li>
 * </ul>
 *
 * <p>Registered always; every handler stands down unless this mod's raids are the ones in use.
 */
public final class RaidEvents {

    /** Current Java's Raid Omen: 30 seconds of warning. */
    private static final int RAID_OMEN_TICKS = 600;

    /** 1.14's Bad Omen from a captain: 100 minutes. */
    private static final int BAD_OMEN_TICKS = 120000;

    private static final String OMEN_POS = "RaidOmenPos";

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        if (!event.getWorld().isRemote) {
            GameRules rules = event.getWorld().getGameRules();
            if (!rules.hasRule(RaidManager.DISABLE_RAIDS)) {
                rules.addGameRule(RaidManager.DISABLE_RAIDS, "false", GameRules.ValueType.BOOLEAN_VALUE);
            }
        }
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.world instanceof WorldServer && Raids.usingOwnRaids()) {
            RaidManager.get((WorldServer) event.world).tick();
        }
    }

    /** Bad Omen, carried into a village, becomes a raid. */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || !(player.world instanceof WorldServer) || !Raids.usingOwnRaids()
                || (player.ticksExisted + player.getEntityId()) % 10 != 0) {
            return;
        }

        PotionEffect omen = ModEffects.badOmenOn(player);
        if (omen == null || player.isSpectator() || !canRaidHere((WorldServer) player.world, new BlockPos(player))) {
            return;
        }

        BlockPos pos = new BlockPos(player);
        if (!RaidVillages.isVillage(player.world, pos)) {
            return;
        }

        WorldServer world = (WorldServer) player.world;
        VillageRaid existing = RaidManager.get(world).findRaid(pos);
        ModEffects.clearBadOmen(player);

        if (existing != null && existing.isStarted() && existing.getBadOmenLevel() >= VillageRaid.MAX_LEVEL) {
            // A raid at full strength takes the omen and gives nothing for it, as in 1.14.
            return;
        }

        if (ModConfig.raids.raidOmen) {
            NBTTagCompound data = player.getEntityData();
            data.setLong(RetroFutureVillageAndPillage.MOD_ID + ":" + OMEN_POS, pos.toLong());
            player.addPotionEffect(new PotionEffect(ModEffects.raidOmen, RAID_OMEN_TICKS, omen.getAmplifier(), false, true));
        } else if (RaidManager.get(world).startOrExtend(pos, omen.getAmplifier() + 1) != null) {
            com.canoestudio.retrofuturevillageandpillage.block.ModStats.award(player, com.canoestudio.retrofuturevillageandpillage.block.ModStats.raidTrigger);
            if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
                com.canoestudio.retrofuturecore.advancement.ModernTriggers.player((net.minecraft.entity.player.EntityPlayerMP) player, "minecraft:voluntary_exile");
            }
        }
    }

    /** The Raid Omen has run out: the raid begins where it was taken. */
    @SubscribeEvent
    public void onPotionExpired(PotionEvent.PotionExpiryEvent event) {
        PotionEffect effect = event.getPotionEffect();
        EntityLivingBase entity = event.getEntityLiving();
        if (effect == null || effect.getPotion() != ModEffects.raidOmen || !(entity.world instanceof WorldServer)
                || !Raids.usingOwnRaids() || !(entity instanceof EntityPlayerMP) || ((EntityPlayerMP) entity).isSpectator()) {
            return;
        }

        WorldServer world = (WorldServer) entity.world;
        if (!canRaidHere(world, new BlockPos(entity))) {
            return;
        }

        String key = RetroFutureVillageAndPillage.MOD_ID + ":" + OMEN_POS;
        BlockPos at = entity.getEntityData().hasKey(key)
                ? BlockPos.fromLong(entity.getEntityData().getLong(key)) : new BlockPos(entity);
        entity.getEntityData().removeTag(key);

        if (RaidManager.get(world).startOrExtend(at, effect.getAmplifier() + 1) != null) {
            com.canoestudio.retrofuturevillageandpillage.block.ModStats.award((EntityPlayer) entity,
                    com.canoestudio.retrofuturevillageandpillage.block.ModStats.raidTrigger);
            com.canoestudio.retrofuturecore.advancement.ModernTriggers.player((net.minecraft.entity.player.EntityPlayerMP) entity, "minecraft:voluntary_exile");
        }
    }

    /** The omens' own sounds, as current Java plays them when one takes hold. */
    @SubscribeEvent
    public void onPotionAdded(PotionEvent.PotionAddedEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote || event.getOldPotionEffect() != null) {
            return;
        }

        Potion potion = event.getPotionEffect().getPotion();
        SoundEvent sound = potion == ModEffects.raidOmen ? ModSounds.raidOmen
                : potion == ModEffects.badOmen ? ModSounds.badOmen : null;
        if (sound != null) {
            entity.world.playSound(null, entity.posX, entity.posY, entity.posZ, sound, SoundCategory.NEUTRAL, 1.0F, 1.0F);
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof EntityLiving) || !(event.getEntityLiving().world instanceof WorldServer)
                || !Raids.usingOwnRaids()) {
            return;
        }

        EntityLiving dead = (EntityLiving) event.getEntityLiving();
        WorldServer world = (WorldServer) dead.world;
        Entity killer = event.getSource().getTrueSource();
        RaidManager manager = RaidManager.get(world);
        VillageRaid raid = manager.raidOf(dead);

        if (raid != null) {
            if (RaiderData.isLeader(dead)) {
                raid.removeLeader(RaiderData.wave(dead));
            }
            if (killer instanceof EntityPlayer) {
                raid.addHero(killer);
            }
            raid.leaveRaid(dead, false);
            return;
        }

        boolean captain = OminousBanner.isOminous(dead.getItemStackFromSlot(EntityEquipmentSlot.HEAD));
        if (captain && OminousBottles.captainsDropBottles()) {
            // 1.21's pillager loot table: a captain not in a raid drops a bottle, I to V, whatever killed it.
            // Other illager captains drop none (MC-270014, works as intended).
            if (dead instanceof EntityPillager) {
                dead.entityDropItem(OminousBottles.bottle(dead.getRNG().nextInt(OminousBottles.LEVELS)), 0.0F);
            }
            return;
        }

        // A captain a player killed away from any raid: 1.14's Bad Omen.
        if (captain && killer instanceof EntityPlayer && manager.findRaid(new BlockPos(dead)) == null) {
            EntityPlayer player = (EntityPlayer) killer;
            PotionEffect had = player.getActivePotionEffect(ModEffects.badOmen);
            int level = had == null ? 0 : Math.min(had.getAmplifier() + 1, 4);
            player.removePotionEffect(ModEffects.badOmen);
            player.addPotionEffect(new PotionEffect(ModEffects.badOmen, BAD_OMEN_TICKS, level, false, false));
        }
    }

    /**
     * 1.14's {@code WitchEntity.performRangedAttack}: a witch throwing at a raider throws healing if it is down to 4
     * health or less, regeneration otherwise, and then lets it go. 1.12.2's witch throws harm at whatever it targets,
     * so the potion is changed as it leaves her hand. Raid witches pick raiders out with
     * {@link RaiderGoals.HealRaiders}.
     */
    @SubscribeEvent
    public void onPotionThrown(EntityJoinWorldEvent event) {
        if (!(event.getWorld() instanceof WorldServer) || !(event.getEntity() instanceof net.minecraft.entity.projectile.EntityPotion)
                || !Raids.usingOwnRaids()) {
            return;
        }
        net.minecraft.entity.projectile.EntityPotion potion = (net.minecraft.entity.projectile.EntityPotion) event.getEntity();
        if (!(potion.getThrower() instanceof net.minecraft.entity.monster.EntityWitch)) {
            return;
        }
        net.minecraft.entity.monster.EntityWitch witch = (net.minecraft.entity.monster.EntityWitch) potion.getThrower();
        EntityLivingBase target = witch.getAttackTarget();
        if (target == null || target instanceof net.minecraft.entity.monster.EntityWitch || !Raids.isRaider(target)) {
            return;
        }
        potion.setItem(net.minecraft.potion.PotionUtils.addPotionToItemStack(
                new net.minecraft.item.ItemStack(net.minecraft.init.Items.SPLASH_POTION),
                target.getHealth() <= 4.0F ? net.minecraft.init.PotionTypes.HEALING : net.minecraft.init.PotionTypes.REGENERATION));
        witch.setAttackTarget(null);
    }

    @SubscribeEvent
    public void onJoinWorld(EntityJoinWorldEvent event) {
        if (event.getWorld() instanceof WorldServer && event.getEntity() instanceof EntityLiving
                && Raids.usingOwnRaids() && RaiderData.raidId((EntityLiving) event.getEntity()) != 0) {
            RaidManager.get((WorldServer) event.getWorld()).rejoin((EntityLiving) event.getEntity());
        }
    }

    @SubscribeEvent
    public void onDespawnCheck(LivingSpawnEvent.AllowDespawn event) {
        if (event.getEntityLiving() instanceof EntityLiving && event.getWorld() instanceof WorldServer
                && Raids.usingOwnRaids()
                && RaidManager.get((WorldServer) event.getWorld()).raidOf(event.getEntityLiving()) != null) {
            event.setResult(Event.Result.DENY);
        }
    }

    private static boolean canRaidHere(WorldServer world, BlockPos at) {
        return world.getDifficulty() != EnumDifficulty.PEACEFUL
                && RaidManager.allowedAt(world, at)
                && !world.getGameRules().getBoolean(RaidManager.DISABLE_RAIDS);
    }
}
