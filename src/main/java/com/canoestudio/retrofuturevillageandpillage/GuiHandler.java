package com.canoestudio.retrofuturevillageandpillage;

import com.canoestudio.retrofuturevillageandpillage.block.ContainerFurnaceVariant;
import com.canoestudio.retrofuturevillageandpillage.block.TileEntityFurnaceVariant;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

import javax.annotation.Nullable;

/**
 * Opens this mod's screens.
 *
 * <p>The barrel deliberately does not come through here: it reports itself as a chest-shaped
 * container, so vanilla's own window handling opens it with no handler involved. The furnaces do,
 * because they reuse vanilla's container but need their own background - and there is no vanilla
 * route for that pairing.
 */
public class GuiHandler implements IGuiHandler {

    public static final int FURNACE = 0;
    public static final int GRINDSTONE = 1;
    public static final int CARTOGRAPHY = 2;
    public static final int STONECUTTER = 3;
    public static final int LECTERN = 4;
    public static final int LOOM = 5;
    public static final int FLETCHING = 6;
    public static final int SMITHING = 7;

    @Override
    @Nullable
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));

        if (id == FURNACE && tile instanceof TileEntityFurnaceVariant) {
            return new ContainerFurnaceVariant(player.inventory, (TileEntityFurnaceVariant) tile);
        }
        if (id == GRINDSTONE) {
            return new com.canoestudio.retrofuturevillageandpillage.block.ContainerGrindstone(
                    player.inventory, world, new BlockPos(x, y, z));
        }
        if (id == CARTOGRAPHY) {
            return new com.canoestudio.retrofuturevillageandpillage.block.ContainerCartographyTable(
                    player.inventory, world, new BlockPos(x, y, z));
        }
        if (id == STONECUTTER) {
            return cutter(player, world, new BlockPos(x, y, z),
                    com.canoestudio.retrofuturevillageandpillage.block.CutterKind.STONE, "stonecutter");
        }
        if (id == FLETCHING) {
            return fletching(player, world, new BlockPos(x, y, z));
        }
        if (id == LECTERN && tile instanceof com.canoestudio.retrofuturevillageandpillage.block.TileEntityLectern) {
            return new com.canoestudio.retrofuturevillageandpillage.block.ContainerLectern(
                    (com.canoestudio.retrofuturevillageandpillage.block.TileEntityLectern) tile);
        }
        if (id == LOOM) {
            return new com.canoestudio.retrofuturevillageandpillage.block.ContainerLoom(
                    player.inventory, world, new BlockPos(x, y, z));
        }
        if (id == SMITHING) {
            return new com.canoestudio.retrofuturevillageandpillage.block.ContainerSmithingTable(
                    player.inventory, world, new BlockPos(x, y, z));
        }
        return null;
    }

    @Override
    @Nullable
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));

        if (id == FURNACE && tile instanceof TileEntityFurnaceVariant) {
            return furnaceScreen((TileEntityFurnaceVariant) tile, player);
        }
        if (id == GRINDSTONE) {
            return grindstoneScreen(player, world, new BlockPos(x, y, z));
        }
        if (id == CARTOGRAPHY) {
            return cartographyScreen(player, world, new BlockPos(x, y, z));
        }
        if (id == STONECUTTER) {
            return cutterScreen(player, world, new BlockPos(x, y, z),
                    com.canoestudio.retrofuturevillageandpillage.block.CutterKind.STONE,
                    "stonecutter", "Stonecutter");
        }
        if (id == FLETCHING) {
            return new com.canoestudio.retrofuturevillageandpillage.client.GuiFletchingTable(player.inventory,
                    fletching(player, world, new BlockPos(x, y, z)));
        }
        if (id == LECTERN && tile instanceof com.canoestudio.retrofuturevillageandpillage.block.TileEntityLectern) {
            return lecternScreen((com.canoestudio.retrofuturevillageandpillage.block.TileEntityLectern) tile);
        }
        if (id == LOOM) {
            return loomScreen(player, world, new BlockPos(x, y, z));
        }
        if (id == SMITHING) {
            return smithingScreen(player, world, new BlockPos(x, y, z));
        }
        return null;
    }

    /**
     * Split out so the client-only screen class is named in a method the server never executes -
     * the same reason the packet handlers do it.
     */
    private Object furnaceScreen(TileEntityFurnaceVariant furnace, EntityPlayer player) {
        return new com.canoestudio.retrofuturevillageandpillage.client.GuiFurnaceVariant(player.inventory, furnace);
    }

    private Object grindstoneScreen(EntityPlayer player, World world, BlockPos pos) {
        return new com.canoestudio.retrofuturevillageandpillage.client.GuiGrindstone(player.inventory,
                new com.canoestudio.retrofuturevillageandpillage.block.ContainerGrindstone(
                        player.inventory, world, pos));
    }

    private Object lecternScreen(com.canoestudio.retrofuturevillageandpillage.block.TileEntityLectern lectern) {
        return new com.canoestudio.retrofuturevillageandpillage.client.GuiLectern(
                new com.canoestudio.retrofuturevillageandpillage.block.ContainerLectern(lectern));
    }

    /**
     * Both saws, which are the same machine told to work a different material - see
     * {@code CutterKind}. The block is passed in so the container knows which one to check the
     * player is still standing at.
     */
    private com.canoestudio.retrofuturevillageandpillage.block.ContainerStonecutter cutter(
            EntityPlayer player, World world, BlockPos pos,
            com.canoestudio.retrofuturevillageandpillage.block.CutterKind kind, String name) {
        return new com.canoestudio.retrofuturevillageandpillage.block.ContainerStonecutter(
                player.inventory, world, pos, kind,
                net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.getValue(
                        new net.minecraft.util.ResourceLocation(
                                com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage.MOD_ID, name)));
    }

    /**
     * The fletching table's two tabs. The block is whatever stands there, which is Future MC's fletching table
     * when that is the one right-clicked (see {@code compat.FutureMc}).
     */
    private com.canoestudio.retrofuturevillageandpillage.block.ContainerFletchingTable fletching(
            EntityPlayer player, World world, BlockPos pos) {
        return new com.canoestudio.retrofuturevillageandpillage.block.ContainerFletchingTable(
                player.inventory, world, pos, world.getBlockState(pos).getBlock());
    }

    private Object cutterScreen(EntityPlayer player, World world, BlockPos pos,
                                com.canoestudio.retrofuturevillageandpillage.block.CutterKind kind,
                                String name, String fallbackTitle) {
        return new com.canoestudio.retrofuturevillageandpillage.client.GuiStonecutter(player.inventory,
                cutter(player, world, pos, kind, name),
                "container.retrofuturevillageandpillage." + name, fallbackTitle);
    }

    private Object loomScreen(EntityPlayer player, World world, BlockPos pos) {
        return new com.canoestudio.retrofuturevillageandpillage.client.GuiLoom(player.inventory,
                new com.canoestudio.retrofuturevillageandpillage.block.ContainerLoom(
                        player.inventory, world, pos));
    }

    private Object smithingScreen(EntityPlayer player, World world, BlockPos pos) {
        return new com.canoestudio.retrofuturevillageandpillage.client.GuiSmithingTable(player.inventory,
                new com.canoestudio.retrofuturevillageandpillage.block.ContainerSmithingTable(
                        player.inventory, world, pos));
    }

    private Object cartographyScreen(EntityPlayer player, World world, BlockPos pos) {
        return new com.canoestudio.retrofuturevillageandpillage.client.GuiCartographyTable(player.inventory,
                new com.canoestudio.retrofuturevillageandpillage.block.ContainerCartographyTable(
                        player.inventory, world, pos));
    }
}
