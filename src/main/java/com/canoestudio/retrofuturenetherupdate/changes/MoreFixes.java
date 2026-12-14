package com.canoestudio.retrofuturenetherupdate.changes;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.common.Content;
import com.canoestudio.retrofuturenetherupdate.common.Sounds;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.BlockLiquid;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityParrot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.RecipeRepairItem;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MoreFixes {

    static final Map<String, SoundEvent> IMITATE = new LinkedHashMap<String, SoundEvent>();
    static SoundEvent snowGolemShear;

    private static boolean on() {
        return ModConfig.changes.enabled;
    }

    static void preInit() {
        for (String mob : new String[] {"hoglin", "piglin", "piglin_brute", "zoglin"}) {
            IMITATE.put(mob, Sounds.event("entity.parrot.imitate." + mob));
        }
        snowGolemShear = Sounds.event("entity.snow_golem.shear");
    }

    static void init() {
        if (ModConfig.changes.parrotNetherMobs) {
            parrots();
        }
    }

    // Parrots ----------------------------------------------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    public static Map<Class<? extends Entity>, SoundEvent> mimicSounds() throws IllegalAccessException {
        for (Field f : EntityParrot.class.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) && Map.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                Map<?, ?> map = (Map<?, ?>) f.get(null);
                if (map.containsKey(net.minecraft.entity.monster.EntityBlaze.class)) {
                    return (Map<Class<? extends Entity>, SoundEvent>) map;
                }
            }
        }
        throw new IllegalStateException("EntityParrot's mimic sound map not found");
    }

    static void parrots() {
        try {
            Map<Class<? extends Entity>, SoundEvent> map = mimicSounds();
            for (Map.Entry<String, SoundEvent> e : IMITATE.entrySet()) {
                EntityEntry entry = ForgeRegistries.ENTITIES.getValue(Content.id(e.getKey()));
                if (entry != null) {
                    map.put(entry.getEntityClass(), e.getValue());
                }
            }
        } catch (RuntimeException | IllegalAccessException e) {
            RetroFutureNetherUpdate.LOGGER.warn("Parrots could not be taught the nether mobs' sounds.", e);
        }
    }

    // Snow golems ------------------------------------------------------------------------------------------------------

    static ItemStack carvedPumpkin() {
        Item carved = Loader.isModLoaded("retrofutureupdateaquatic")
                ? ForgeRegistries.ITEMS.getValue(new ResourceLocation("retrofutureupdateaquatic", "carved_pumpkin")) : null;
        return new ItemStack(carved != null && carved != Items.AIR ? carved : Item.getItemFromBlock(Blocks.PUMPKIN));
    }

    public static boolean shearingOn() {
        return on() && ModConfig.changes.snowGolemShearing;
    }

    public static void sheared(EntitySnowman golem) {
        golem.world.playSound(null, golem.posX, golem.posY, golem.posZ, snowGolemShear, SoundCategory.PLAYERS, 1.0F, 1.0F);
        golem.entityDropItem(carvedPumpkin(), 1.7F);
    }

    @SubscribeEvent
    public void shear(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof EntitySnowman) || !(event.getItemStack().getItem() instanceof ItemShears) || !shearingOn()) {
            return;
        }
        EntitySnowman golem = (EntitySnowman) event.getTarget();
        if (!golem.isPumpkinEquipped() || !golem.isEntityAlive()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (!golem.world.isRemote) {
            golem.setPumpkinEquipped(false);
            sheared(golem);
            event.getItemStack().damageItem(1, event.getEntityPlayer());
        }
    }

    // Creative buckets -------------------------------------------------------------------------------------------------

    static void giveFilled(EntityPlayer player, Item filled) {
        ItemStack stack = new ItemStack(filled);
        if (!player.inventory.hasItemStack(stack)) {
            player.inventory.addItemStackToInventory(stack);
        }
    }

    @SubscribeEvent
    public void bucket(FillBucketEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        RayTraceResult target = event.getTarget();
        if (player.world.isRemote || !player.capabilities.isCreativeMode || event.getEmptyBucket().getItem() != Items.BUCKET || target == null
                || target.typeOfHit != RayTraceResult.Type.BLOCK || !on() || !ModConfig.changes.creativeBuckets) {
            return;
        }
        BlockPos pos = target.getBlockPos();
        if (!event.getWorld().isBlockModifiable(player, pos) || !player.canPlayerEdit(pos.offset(target.sideHit), target.sideHit, event.getEmptyBucket())) {
            return;
        }
        IBlockState state = event.getWorld().getBlockState(pos);
        if (!(state.getBlock() instanceof BlockLiquid) || state.getValue(BlockLiquid.LEVEL) != 0) {
            return;
        }
        if (state.getMaterial() == Material.WATER) {
            giveFilled(player, Items.WATER_BUCKET);
        } else if (state.getMaterial() == Material.LAVA) {
            giveFilled(player, Items.LAVA_BUCKET);
        }
    }

    @SubscribeEvent
    public void milk(PlayerInteractEvent.EntityInteract event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!(event.getTarget() instanceof EntityCow) || event.getItemStack().getItem() != Items.BUCKET || !player.capabilities.isCreativeMode
                || ((EntityCow) event.getTarget()).isChild() || !on() || !ModConfig.changes.creativeBuckets) {
            return;
        }
        // 1.12.2's cow does nothing for a Creative player; 1.16's milks it.
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (!player.world.isRemote) {
            player.playSound(SoundEvents.ENTITY_COW_MILK, 1.0F, 1.0F);
            giveFilled(player, Items.MILK_BUCKET);
        }
    }

    // Facing the bed ---------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.player instanceof EntityPlayerMP) || event.isEndConquered() || !on() || !ModConfig.changes.respawnFacing) {
            return;
        }
        face((EntityPlayerMP) event.player);
    }

    public static boolean face(EntityPlayerMP player) {
        BlockPos bed = player.getBedLocation(player.dimension);
        if (bed == null || player.getDistanceSqToCenter(bed) > 9.0D) {
            return false;
        }
        IBlockState state = player.world.getBlockState(bed);
        if (!state.getBlock().isBed(state, player.world, bed, player)) {
            return false;
        }
        float yaw = Content.yawToward(new Vec3d(player.posX, player.posY, player.posZ), bed);
        player.connection.setPlayerLocation(player.posX, player.posY, player.posZ, yaw, 0.0F);
        return true;
    }

    // Grid repair keeps curses -----------------------------------------------------------------------------------------

    @SubscribeEvent
    public void recipes(RegistryEvent.Register<IRecipe> event) {
        event.getRegistry().register(new CurseRepair().setRegistryName(new ResourceLocation("minecraft", "repairitem")));
    }

    public static final class CurseRepair extends RecipeRepairItem {

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack out = super.getCraftingResult(inv);
            if (out.isEmpty() || !on() || !ModConfig.changes.curseRepair) {
                return out;
            }
            Map<Enchantment, Integer> curses = new LinkedHashMap<Enchantment, Integer>();
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack.isEmpty()) {
                    continue;
                }
                for (Map.Entry<Enchantment, Integer> e : EnchantmentHelper.getEnchantments(stack).entrySet()) {
                    if (e.getKey().isCurse()) {
                        Integer had = curses.get(e.getKey());
                        curses.put(e.getKey(), had == null ? e.getValue() : Math.max(had, e.getValue()));
                    }
                }
            }
            if (!curses.isEmpty()) {
                EnchantmentHelper.setEnchantments(curses, out);
            }
            return out;
        }
    }
}
