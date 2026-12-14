package com.canoestudio.retrofuturenetherupdate.changes;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.common.AngerGameRules;
import com.canoestudio.retrofuturenetherupdate.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockVine;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityParrot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class SmallHooks {

    private SmallHooks() {
    }

    private static boolean on() {
        return ModConfig.changes.enabled;
    }

    // P12: withers on soul soil -------------------------------------------------------------------------------

    @javax.annotation.Nullable
    private static Block soulSoil;
    private static boolean soulSoilLooked;

    @javax.annotation.Nullable
    static Block soulSoil() {
        if (!soulSoilLooked) {
            soulSoil = Owners.ourBlock("soul_soil");
            soulSoilLooked = soulSoil != null || net.minecraftforge.fml.common.Loader.instance().hasReachedState(
                    net.minecraftforge.fml.common.LoaderState.AVAILABLE);
        }
        return soulSoil;
    }

    public static com.google.common.base.Predicate<IBlockState> witherBase(final Block block) {
        return new com.google.common.base.Predicate<IBlockState>() {
            @Override
            public boolean apply(@javax.annotation.Nullable IBlockState state) {
                if (state == null) {
                    return false;
                }
                Block b = state.getBlock();
                return b == block || on() && ModConfig.changes.witherSoulSoil && b != null && b == soulSoil();
            }
        };
    }

    // P13: mobs avoid magma --------------------------------------------------------------------------------------

    public static PathNodeType neighbors(PathNodeType result, IBlockAccess world, int x, int y, int z) {
        if (result != PathNodeType.WALKABLE || !on() || !ModConfig.changes.magmaPathing) {
            return result;
        }
        BlockPos.PooledMutableBlockPos pos = BlockPos.PooledMutableBlockPos.retain();
        try {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if ((dx != 0 || dz != 0) && world.getBlockState(pos.setPos(x + dx, y + dy, z + dz)).getBlock() == Blocks.MAGMA) {
                            return PathNodeType.DANGER_FIRE;
                        }
                    }
                }
            }
        } finally {
            pos.release();
        }
        return result;
    }

    // P14: hoe enchantments ---------------------------------------------------------------------------------------

    public static boolean hoeDigger(Item item) {
        return item instanceof ItemHoe && on() && ModConfig.changes.hoeEnchanting;
    }

    private static final Field HOE_MATERIAL = ReflectionHelper.findField(ItemHoe.class, "toolMaterial", "field_77843_a");

    public static int hoeEnchantability(ItemHoe hoe) {
        if (!on() || !ModConfig.changes.hoeEnchanting) {
            return 0;
        }
        try {
            Item.ToolMaterial material = (Item.ToolMaterial) HOE_MATERIAL.get(hoe);
            return material == null ? 0 : material.getEnchantability();
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    // P15: compasses and Curse of Vanishing ----------------------------------------------------------------------

    public static boolean vanishingCompass(Enchantment enchantment, ItemStack stack) {
        if (enchantment != Enchantments.VANISHING_CURSE || !on() || !ModConfig.changes.compassVanishing) {
            return false;
        }
        Item item = stack.getItem();
        return item == Items.COMPASS || item == Owners.ours("lodestone_compass");
    }

    // P16: parrot imitation ----------------------------------------------------------------------------------------

    private static final Field MIMIC_SOUNDS = ReflectionHelper.findField(EntityParrot.class, "MIMIC_SOUNDS");
    private static Method vanillaMimic;

    public static boolean parrotActive() {
        return on() && ModConfig.changes.parrotImitation;
    }

    public static boolean parrotTick(World world, Entity parrot) {
        if (!parrotActive()) {
            try {
                if (vanillaMimic == null) {
                    vanillaMimic = ReflectionHelper.findMethod(EntityParrot.class, "playMimicSound", "func_192006_b", World.class, Entity.class);
                }
                return (Boolean) vanillaMimic.invoke(null, world, parrot);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return world.rand.nextInt(400) == 0 && imitateNearbyMobs(world, parrot);
    }

    public static void shoulderParrot(World world, Entity player) {
        if (player.isSilent() || world.rand.nextInt(200) != 0) {
            return;
        }
        if (!imitateNearbyMobs(world, player)) {
            world.playSound(null, player.posX, player.posY, player.posZ, ambient(world, world.rand), player.getSoundCategory(), 1.0F,
                    pitch(world.rand));
        }
    }

    public static boolean imitateNearbyMobs(World world, Entity entity) {
        if (!entity.isEntityAlive() || entity.isSilent() || world.rand.nextInt(2) != 0) {
            return false;
        }
        final Map<Class<? extends Entity>, SoundEvent> sounds = mimicSounds();
        List<EntityLiving> list = world.getEntitiesWithinAABB(EntityLiving.class, entity.getEntityBoundingBox().grow(20.0D),
                new com.google.common.base.Predicate<EntityLiving>() {
                    @Override
                    public boolean apply(@javax.annotation.Nullable EntityLiving e) {
                        return e != null && sounds.containsKey(e.getClass());
                    }
                });
        if (list.isEmpty()) {
            return false;
        }
        EntityLiving mob = list.get(world.rand.nextInt(list.size()));
        if (mob.isSilent()) {
            return false;
        }
        world.playSound(null, entity.posX, entity.posY, entity.posZ, sounds.get(mob.getClass()), entity.getSoundCategory(), 0.7F,
                pitch(world.rand));
        return true;
    }

    private static SoundEvent ambient(World world, Random rand) {
        if (world.getDifficulty() != EnumDifficulty.PEACEFUL && rand.nextInt(1000) == 0) {
            List<SoundEvent> list = new ArrayList<SoundEvent>(mimicSounds().values());
            SoundEvent sound = list.isEmpty() ? null : list.get(rand.nextInt(list.size()));
            return sound == null ? SoundEvents.ENTITY_PARROT_AMBIENT : sound;
        }
        return SoundEvents.ENTITY_PARROT_AMBIENT;
    }

    private static float pitch(Random rand) {
        return (rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F;
    }

    @SuppressWarnings("unchecked")
    static Map<Class<? extends Entity>, SoundEvent> mimicSounds() {
        try {
            return (Map<Class<? extends Entity>, SoundEvent>) MIMIC_SOUNDS.get(null);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    // P17: snow golems and water bottles --------------------------------------------------------------------------

    public static boolean waterSensitive(EntityLivingBase entity) {
        if (!on()) {
            return false;
        }
        if (entity instanceof EntitySnowman) {
            return ModConfig.changes.snowGolemWater;
        }
        return STRIDER.equals(net.minecraft.entity.EntityList.getKey(entity));
    }

    private static final ResourceLocation STRIDER = com.canoestudio.retrofuturenetherupdate.common.Content.id("strider");

    // P26: Thorns' armor wear ---------------------------------------------------------------------------------------

    public static boolean thornsActive() {
        return on() && ModConfig.changes.thornsWear;
    }

    public static void thorns(EntityLivingBase user, Entity attacker, int level) {
        Random random = user.getRNG();
        ItemStack stack = net.minecraft.enchantment.EnchantmentHelper.getEnchantedItem(Enchantments.THORNS, user);
        if (!net.minecraft.enchantment.EnchantmentThorns.shouldHit(level, random)) {
            return;
        }
        if (attacker != null) {
            attacker.attackEntityFrom(net.minecraft.util.DamageSource.causeThornsDamage(user),
                    (float) net.minecraft.enchantment.EnchantmentThorns.getDamage(level, random));
        }
        if (stack.isEmpty()) {
            return;
        }
        // 1.12.2's EnchantmentThorns.damageArmor, with Forge's ISpecialArmor.
        int slot = -1;
        int x = 0;
        for (ItemStack i : user.getArmorInventoryList()) {
            if (i == stack) {
                slot = x;
                break;
            }
            x++;
        }
        if (slot == -1 || !(stack.getItem() instanceof net.minecraftforge.common.ISpecialArmor)) {
            stack.damageItem(2, user);
        } else {
            ((net.minecraftforge.common.ISpecialArmor) stack.getItem()).damageArmor(user, stack,
                    net.minecraft.util.DamageSource.causeThornsDamage(user), 2, slot);
        }
    }

    // P27: ladders and tripwire hooks on power sources ---------------------------------------------------------------

    public static boolean attachRefusesPower(IBlockState state) {
        return !(on() && ModConfig.changes.attachToPower) && state.canProvidePower();
    }

    // P18: undead horses on a lead ---------------------------------------------------------------------------------

    public static boolean leashActive() {
        return on() && ModConfig.changes.undeadHorseLeash;
    }

    public static boolean canLeash(AbstractHorse horse) {
        return !horse.getLeashed();
    }

    // P19: walls and panes -----------------------------------------------------------------------------------------

    public static boolean wallToPane(IBlockAccess world, BlockPos pos) {
        return on() && ModConfig.changes.wallsPanes && world.getBlockState(pos).getBlock() instanceof BlockPane;
    }

    // P20: furnace XP -------------------------------------------------------------------------------------------------

    public static void furnaceBroken(World world, BlockPos pos) {
        if (world.isRemote || !on() || !ModConfig.changes.furnaceXp) {
            return;
        }
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof TileEntityFurnace)) {
            return;
        }
        ItemStack out = ((TileEntityFurnace) tile).getStackInSlot(2);
        if (out.isEmpty()) {
            return;
        }
        float each = FurnaceRecipes.instance().getSmeltingExperience(out);
        float total = out.getCount() * each;
        int xp = MathHelper.floor(total);
        float frac = total - xp;
        if (frac != 0.0F && Math.random() < frac) {
            xp++;
        }
        while (xp > 0) {
            int orb = EntityXPOrb.getXPSplit(xp);
            xp -= orb;
            world.spawnEntity(new EntityXPOrb(world, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, orb));
        }
    }

    // P21: suffocation --------------------------------------------------------------------------------------------------

    public static boolean suffocates() {
        return on() && ModConfig.changes.suffocation;
    }

    // P28: grass and mycelium under water ------------------------------------------------------------------------------

    public static boolean drown(World world, BlockPos pos) {
        if (!(on() && ModConfig.changes.grassDrowns) || world.isRemote || !world.isAreaLoaded(pos, 3)) {
            return false;
        }
        BlockPos up = pos.up();
        if (!fullWater(world, up)) {
            return false;
        }
        world.setBlockState(pos, Blocks.DIRT.getDefaultState());
        return true;
    }

    public static boolean fullWater(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getMaterial() == net.minecraft.block.material.Material.WATER
                && state.getPropertyKeys().contains(net.minecraft.block.BlockLiquid.LEVEL)) {
            int level = state.getValue(net.minecraft.block.BlockLiquid.LEVEL);
            if (level == 0 || level >= 8) {
                return true;
            }
        }
        return com.canoestudio.retrofuturecore.waterlog.Waterlogging.hasWaterSource(world, pos);
    }

    // P22: ghast sound range -------------------------------------------------------------------------------------------

    public static boolean ghastActive() {
        return on() && ModConfig.changes.ghastSoundRange;
    }

    // P23: armor stands in grass and snow -------------------------------------------------------------------------------

    public static boolean armorStandClear(World world, BlockPos pos) {
        if (on() && ModConfig.changes.armorStandPlacement) {
            return false;
        }
        return world.setBlockToAir(pos);
    }

    // P24: universal anger ------------------------------------------------------------------------------------------------

    public static boolean ignoreHurtByPlayer(EntityCreature owner) {
        return owner.getRevengeTarget() instanceof EntityPlayer && AngerGameRules.universalAnger(owner.world);
    }

    // P25: climbing steps -----------------------------------------------------------------------------------------------

    private static volatile Set<Block> climbable;

    public static boolean climbable(Block block, Block ladder) {
        if (block == ladder) {
            return true;
        }
        if (block == null || !on() || !ModConfig.changes.vineClimbing) {
            return false;
        }
        return block instanceof BlockVine || climbableBlocks().contains(block);
    }

    private static Set<Block> climbableBlocks() {
        Set<Block> set = climbable;
        if (set == null) {
            set = Collections.newSetFromMap(new java.util.IdentityHashMap<Block, Boolean>());
            for (String name : new String[] {"weeping_vines", "weeping_vines_plant", "twisting_vines", "twisting_vines_plant"}) {
                Block b = Owners.ourBlock(name);
                if (b != null) {
                    set.add(b);
                }
            }
            Block scaffolding = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(Owners.VILLAGE_AND_PILLAGE, "scaffolding"));
            if (scaffolding != null && scaffolding != Blocks.AIR) {
                set.add(scaffolding);
            }
            if (net.minecraftforge.fml.common.Loader.instance().hasReachedState(net.minecraftforge.fml.common.LoaderState.AVAILABLE)) {
                climbable = set;
            }
        }
        return set;
    }
}
