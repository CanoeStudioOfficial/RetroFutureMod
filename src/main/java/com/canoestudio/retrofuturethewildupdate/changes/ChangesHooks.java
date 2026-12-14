package com.canoestudio.retrofuturethewildupdate.changes;

import com.canoestudio.retrofuturethewildupdate.ModConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockShulkerBox;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartChest;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.item.EntityMinecartHopper;
import net.minecraft.entity.item.EntityMinecartTNT;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityShulkerBox;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public final class ChangesHooks {

    private ChangesHooks() {
    }

    static boolean on(boolean option) {
        return ModConfig.changes.enabled && option;
    }

    // ------------------------------------------------------------------------------------------
    // P4: minecarts with a block drop themselves (1.19's AbstractMinecart.getDropItem).

    static boolean dropsItself(EntityMinecart cart) {
        Class<?> c = cart.getClass();
        return c == EntityMinecartChest.class || c == EntityMinecartFurnace.class || c == EntityMinecartTNT.class
                || c == EntityMinecartHopper.class;
    }

    public static Item cartItem(Item vanilla, EntityMinecart cart) {
        if (!on(ModConfig.changes.minecarts) || !dropsItself(cart)) {
            return vanilla;
        }
        Class<?> c = cart.getClass();
        return c == EntityMinecartChest.class ? Items.CHEST_MINECART
                : c == EntityMinecartFurnace.class ? Items.FURNACE_MINECART
                : c == EntityMinecartTNT.class ? Items.TNT_MINECART
                : Items.HOPPER_MINECART;
    }

    public static Item cartBlockItem(Item vanilla, EntityMinecart cart) {
        return on(ModConfig.changes.minecarts) && dropsItself(cart) ? Items.AIR : vanilla;
    }

    public static Block cartBlock(Block vanilla, EntityMinecart cart) {
        return on(ModConfig.changes.minecarts) && dropsItself(cart) ? Blocks.AIR : vanilla;
    }

    // ------------------------------------------------------------------------------------------
    // P5: a playing jukebox is a redstone signal source of 15 (1.19.4's JukeboxBlock.isSignalSource/getSignal).

    public static boolean jukeboxIsSource(boolean vanilla) {
        return vanilla || on(ModConfig.changes.jukeboxes);
    }

    public static int jukeboxPower(int vanilla, IBlockAccess world, BlockPos pos) {
        if (!on(ModConfig.changes.jukeboxes)) {
            return vanilla;
        }
        int conducted = world instanceof World ? ((World) world).getStrongPower(pos) : 0;
        return Math.max(Math.max(vanilla, conducted), Jukeboxes.isPlaying(world.getTileEntity(pos)) ? 15 : 0);
    }

    public static boolean jukeboxSideSolid(boolean vanilla) {
        return vanilla || on(ModConfig.changes.jukeboxes);
    }

    // ------------------------------------------------------------------------------------------
    // P6: potions lose their glint (1.19.4 removed PotionItem.isFoil, so only an enchanted potion shines).

    private static final ThreadLocal<ItemStack> POTION_STACK = new ThreadLocal<ItemStack>();

    public static void potionBegin(ItemStack stack) {
        POTION_STACK.set(stack);
    }

    public static boolean potionGlint(boolean vanilla) {
        ItemStack stack = POTION_STACK.get();
        if (stack == null) {
            return vanilla;
        }
        POTION_STACK.remove();
        return potionGlint(vanilla, stack);
    }

    public static boolean potionGlint(boolean vanilla, ItemStack stack) {
        return on(ModConfig.changes.potionGlint) ? stack.isItemEnchanted() : vanilla;
    }

    // ------------------------------------------------------------------------------------------
    // P7: an open shulker box supports blocks on its base only (1.19.3's ShulkerBoxBlock.getBlockSupportShape).

    private static final ThreadLocal<Object[]> SHULKER_ARGS = new ThreadLocal<Object[]>();

    public static void shulkerBegin(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        SHULKER_ARGS.set(new Object[] {world, state, pos, face});
    }

    public static BlockFaceShape shulkerFace(BlockFaceShape vanilla) {
        Object[] args = SHULKER_ARGS.get();
        if (args == null) {
            return vanilla;
        }
        SHULKER_ARGS.remove();
        return shulkerFace(vanilla, (IBlockAccess) args[0], (IBlockState) args[1], (BlockPos) args[2], (EnumFacing) args[3]);
    }

    public static BlockFaceShape shulkerFace(BlockFaceShape vanilla, IBlockAccess world, IBlockState state, BlockPos pos,
                                             EnumFacing face) {
        if (!on(ModConfig.changes.shulkerBoxes) || !(state.getBlock() instanceof BlockShulkerBox)) {
            return vanilla;
        }
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof TileEntityShulkerBox)
                || ((TileEntityShulkerBox) te).getAnimationStatus() == TileEntityShulkerBox.AnimationStatus.CLOSED) {
            return BlockFaceShape.SOLID;
        }
        return face == state.getValue(BlockShulkerBox.FACING).getOpposite() ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
    }
}
