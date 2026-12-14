package com.canoestudio.retrofutureupdateaquatic.trident;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.network.NetworkHandler;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityHusk;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class DrownedConversion {

    public static final String IN_WATER_TIME = RetroFutureUpdateAquatic.MOD_ID + ":InWaterTime";
    public static final String CONVERSION_TIME = RetroFutureUpdateAquatic.MOD_ID + ":DrownedConversionTime";

    public static final int UNDERWATER_TICKS = 600;
    public static final int CONVERSION_TICKS = 300;

    private DrownedConversion() {
    }

    public static boolean converts(Entity entity) {
        return entity.getClass() == EntityZombie.class || entity.getClass() == EntityHusk.class;
    }

    public static boolean isConverting(Entity entity) {
        return entity.getEntityData().hasKey(CONVERSION_TIME);
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        Entity entity = event.getEntityLiving();
        if (entity.world.isRemote || !converts(entity) || !TridentContent.enabled() || !ModConfig.trident.zombiesConvert) {
            return;
        }
        if (tick((EntityZombie) entity)) {
            // The mob is gone; skip the rest of its tick.
            event.setCanceled(true);
        }
    }

    public static boolean tick(EntityZombie zombie) {
        if (!zombie.isEntityAlive()) {
            return false;
        }
        NBTTagCompound data = zombie.getEntityData();
        if (data.hasKey(CONVERSION_TIME)) {
            int left = data.getInteger(CONVERSION_TIME) - 1;
            zombie.setAir(300);
            if (left < 0) {
                convert(zombie);
                return true;
            }
            data.setInteger(CONVERSION_TIME, left);
        } else if (zombie.isInsideOfMaterial(Material.WATER)) {
            int time = (data.hasKey(IN_WATER_TIME) ? data.getInteger(IN_WATER_TIME) : -1) + 1;
            zombie.setAir(300);
            if (time >= UNDERWATER_TICKS) {
                data.removeTag(IN_WATER_TIME);
                data.setInteger(CONVERSION_TIME, CONVERSION_TICKS);
                send(zombie, true);
            } else {
                data.setInteger(IN_WATER_TIME, time);
            }
        } else if (data.hasKey(IN_WATER_TIME)) {
            data.removeTag(IN_WATER_TIME);
        }
        return false;
    }

    public static EntityZombie convert(EntityZombie from) {
        World world = from.world;
        boolean husk = from instanceof EntityHusk;
        EntityZombie to = husk ? new EntityZombie(world) : new EntityDrowned(world);
        copyInto(from, to);
        world.spawnEntity(to);
        from.setDead();
        SoundEvent sound = husk ? TridentSounds.HUSK_CONVERTED_TO_ZOMBIE : TridentSounds.ZOMBIE_CONVERTED_TO_DROWNED;
        world.playSound(null, new BlockPos(from), sound, SoundCategory.HOSTILE, 2.0F,
                (world.rand.nextFloat() - world.rand.nextFloat()) * 0.2F + 1.0F);
        return to;
    }

    static void copyInto(EntityZombie from, EntityZombie to) {
        to.copyLocationAndAnglesFrom(from);
        to.setChild(from.isChild());
        to.setNoAI(from.isAIDisabled());
        if (from.hasCustomName()) {
            to.setCustomNameTag(from.getCustomNameTag());
            to.setAlwaysRenderNameTag(from.getAlwaysRenderNameTag());
        }
        if (from.isNoDespawnRequired()) {
            to.enablePersistence();
        }
        to.setEntityInvulnerable(from.getIsInvulnerable());
        to.setSilent(from.isSilent());
        to.setCanPickUpLoot(from.canPickUpLoot());

        // Drop chances are protected on the mob; its saved form has them.
        NBTTagCompound saved = new NBTTagCompound();
        from.writeEntityToNBT(saved);
        NBTTagList hands = saved.getTagList("HandDropChances", 5);
        NBTTagList armor = saved.getTagList("ArmorDropChances", 5);
        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
            ItemStack stack = from.getItemStackFromSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            to.setItemStackToSlot(slot, stack.copy());
            NBTTagList chances = slot.getSlotType() == EntityEquipmentSlot.Type.HAND ? hands : armor;
            if (slot.getIndex() < chances.tagCount()) {
                to.setDropChance(slot, chances.getFloatAt(slot.getIndex()));
            }
            from.setItemStackToSlot(slot, ItemStack.EMPTY);
        }
        EntityDrowned.applyAttributeBonuses(to,
                to.world.getDifficultyForLocation(new BlockPos(to)).getClampedAdditionalDifficulty());
        if (!(to instanceof EntityDrowned) && from.isBreakDoorsTaskSet()) {
            to.setBreakDoorsAItask(true);
        }
        to.setHealth(to.getMaxHealth());
    }

    private static void send(Entity entity, boolean converting) {
        NetworkHandler.channel.sendToAllTracking(new PacketDrowning(entity.getEntityId(), converting), entity);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        Entity target = event.getTarget();
        if (converts(target) && isConverting(target) && event.getEntityPlayer() instanceof EntityPlayerMP
                && TridentContent.connected((EntityPlayerMP) event.getEntityPlayer())) {
            NetworkHandler.channel.sendTo(new PacketDrowning(target.getEntityId(), true), (EntityPlayerMP) event.getEntityPlayer());
        }
    }
}
