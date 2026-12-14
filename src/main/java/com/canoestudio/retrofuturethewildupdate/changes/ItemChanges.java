package com.canoestudio.retrofuturethewildupdate.changes;

import com.canoestudio.retrofuturethewildupdate.ModConfig;
import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.common.Owners;

import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemElytra;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.potion.PotionUtils;
import net.minecraft.stats.StatList;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.EntityHasProperty;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.world.storage.loot.functions.LootingEnchantBonus;
import net.minecraft.world.storage.loot.functions.SetCount;
import net.minecraft.world.storage.loot.functions.Smelt;
import net.minecraft.world.storage.loot.properties.EntityOnFire;
import net.minecraft.world.storage.loot.properties.EntityProperty;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = RetroFutureWildUpdate.MOD_ID)
public final class ItemChanges {

    private ItemChanges() {
    }

    // ------------------------------------------------------------------------------------------
    // Minecart recipes.

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void recipes(RegistryEvent.Register<IRecipe> event) {
        if (!ChangesHooks.on(ModConfig.changes.minecarts)) {
            return;
        }
        Object[][] carts = {
                {"chest_minecart", Blocks.CHEST, Items.CHEST_MINECART},
                {"furnace_minecart", Blocks.FURNACE, Items.FURNACE_MINECART},
                {"tnt_minecart", Blocks.TNT, Items.TNT_MINECART},
                {"hopper_minecart", Blocks.HOPPER, Items.HOPPER_MINECART},
        };
        for (Object[] c : carts) {
            NonNullList<Ingredient> in = NonNullList.create();
            in.add(Ingredient.fromStacks(new ItemStack((net.minecraft.block.Block) c[1])));
            in.add(Ingredient.fromItem(Items.MINECART));
            ShapelessRecipes recipe = new ShapelessRecipes("", new ItemStack((Item) c[2]), in);
            recipe.setRegistryName(new ResourceLocation("minecraft", (String) c[0]));
            event.getRegistry().register(recipe);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Experience from blown-up ores and spawners.

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void explosion(ExplosionEvent.Detonate event) {
        World world = event.getWorld();
        if (world.isRemote || !ChangesHooks.on(ModConfig.changes.explosionExperience)
                || !world.getGameRules().getBoolean("doTileDrops") || !destroysBlocks(event.getExplosion())
                || !(sourceMob(event.getExplosion()) instanceof EntityPlayer)) {
            return;
        }
        for (BlockPos pos : event.getAffectedBlocks()) {
            IBlockState state = world.getBlockState(pos);
            if (state.getMaterial() == net.minecraft.block.material.Material.AIR
                    || !state.getBlock().canDropFromExplosion(event.getExplosion())) {
                continue;
            }
            int xp = state.getBlock().getExpDrop(state, world, pos, 0);
            while (xp > 0) {
                int orb = EntityXPOrb.getXPSplit(xp);
                xp -= orb;
                world.spawnEntity(new EntityXPOrb(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, orb));
            }
        }
    }

    static boolean destroysBlocks(Explosion explosion) {
        try {
            return ObfuscationReflectionHelper.getPrivateValue(Explosion.class, explosion, "field_82755_b");
        } catch (RuntimeException e) {
            return true;
        }
    }

    static EntityLivingBase sourceMob(Explosion explosion) {
        Entity source;
        try {
            source = ObfuscationReflectionHelper.getPrivateValue(Explosion.class, explosion, "field_77283_e");
        } catch (RuntimeException e) {
            return explosion.getExplosivePlacedBy();
        }
        if (source instanceof EntityTNTPrimed) {
            return ((EntityTNTPrimed) source).getTntPlacedBy();
        }
        if (source instanceof EntityLivingBase) {
            return (EntityLivingBase) source;
        }
        if (source instanceof EntityFireball) {
            return ((EntityFireball) source).shootingEntity;
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------
    // Rabbits.

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void loot(LootTableLoadEvent event) {
        if (!LootTableList.ENTITIES_RABBIT.equals(event.getName()) || !ChangesHooks.on(ModConfig.changes.rabbitDrops)) {
            return;
        }
        LootPool pool = event.getTable().getPool("pool1");
        if (pool == null || pool.removeEntry("minecraft:rabbit") == null) {
            RetroFutureWildUpdate.LOGGER.warn("The rabbit loot table is not vanilla's; its meat drop was left as it is.");
            return;
        }
        pool.addEntry(rabbitMeat());
    }

    static LootEntry rabbitMeat() {
        LootCondition[] none = new LootCondition[0];
        LootCondition onFire = new EntityHasProperty(new EntityProperty[] {new EntityOnFire(true)}, LootContext.EntityTarget.THIS);
        LootFunction[] functions = {
                new SetCount(none, new RandomValueRange(1.0F)),
                new Smelt(new LootCondition[] {onFire}),
                new LootingEnchantBonus(none, new RandomValueRange(0.0F, 1.0F), 0),
        };
        return new LootEntryItem(Items.RABBIT, 1, 0, functions, none, "minecraft:rabbit");
    }

    // ------------------------------------------------------------------------------------------
    // Armor swapping.

    private static final Map<Class<?>, Boolean> PLAIN_USE = new HashMap<Class<?>, Boolean>();

    @SubscribeEvent
    public static void swap(PlayerInteractEvent.RightClickItem event) {
        ItemStack held = event.getItemStack();
        Item item = held.getItem();
        if (!(item instanceof ItemArmor || item instanceof ItemElytra) || !ChangesHooks.on(ModConfig.changes.armorSwap)
                || !plainUse(item)) {
            return;
        }
        EntityPlayer player = event.getEntityPlayer();
        EntityEquipmentSlot slot = EntityLiving.getSlotForItemStack(held);
        ItemStack worn = player.getItemStackFromSlot(slot);
        if (worn.isEmpty() || EnchantmentHelper.hasBindingCurse(worn) || ItemStack.areItemStacksEqual(held, worn)) {
            return;
        }
        if (!player.world.isRemote) {
            player.addStat(StatList.getObjectUseStats(item));
        }
        ItemStack toHand = worn.copy();
        ItemStack toSlot = held.copy();
        player.setItemStackToSlot(slot, toSlot);
        player.setHeldItem(event.getHand(), toHand);
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    static synchronized boolean plainUse(Item item) {
        Boolean known = PLAIN_USE.get(item.getClass());
        if (known == null) {
            Object dev = Launch.blackboard == null ? null : Launch.blackboard.get("fml.deobfuscatedEnvironment");
            String name = Boolean.TRUE.equals(dev) ? "onItemRightClick" : "func_77659_a";
            try {
                Method m = item.getClass().getMethod(name, World.class, EntityPlayer.class, EnumHand.class);
                known = m.getDeclaringClass() == ItemArmor.class || m.getDeclaringClass() == ItemElytra.class;
            } catch (NoSuchMethodException e) {
                known = false;
            }
            PLAIN_USE.put(item.getClass(), known);
        }
        return known;
    }

    // ------------------------------------------------------------------------------------------
    // Scaffolding.

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void fuel(FurnaceFuelBurnTimeEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || !ChangesHooks.on(ModConfig.changes.scaffoldingFuel)) {
            return;
        }
        if (isScaffolding(stack.getItem().getRegistryName())) {
            event.setBurnTime(SCAFFOLDING_BURN_TIME);
        }
    }

    public static final int SCAFFOLDING_BURN_TIME = 50;

    public static boolean isScaffolding(ResourceLocation id) {
        return id != null && Owners.VILLAGE_AND_PILLAGE.equals(id.getNamespace()) && "scaffolding".equals(id.getPath());
    }

    // ------------------------------------------------------------------------------------------
    // Water bottles put out fire.

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void waterBottle(ProjectileImpactEvent.Throwable event) {
        if (event.isCanceled() || !(event.getThrowable() instanceof EntityPotion) || event.getThrowable().world.isRemote
                || !ChangesHooks.on(ModConfig.changes.waterExtinguishes)) {
            return;
        }
        EntityPotion bottle = (EntityPotion) event.getThrowable();
        ItemStack stack = bottle.getPotion();
        if (PotionUtils.getPotionFromItem(stack) != PotionTypes.WATER || !PotionUtils.getEffectsFromStack(stack).isEmpty()) {
            return;
        }
        extinguish(bottle);
    }

    static void extinguish(Entity bottle) {
        AxisAlignedBB box = bottle.getEntityBoundingBox().grow(4.0D, 2.0D, 4.0D);
        for (EntityLivingBase e : bottle.world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            if (bottle.getDistanceSq(e) < 16.0D && e.isBurning() && e.isEntityAlive()) {
                e.extinguish();
            }
        }
    }
}
