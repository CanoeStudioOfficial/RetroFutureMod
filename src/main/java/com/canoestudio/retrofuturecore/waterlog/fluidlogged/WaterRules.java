package com.canoestudio.retrofuturecore.waterlog.fluidlogged;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;
import com.canoestudio.retrofuturecore.waterlog.Waterloggable;

import git.jbredwards.fluidlogged_api.api.block.IFluidloggable;
import git.jbredwards.fluidlogged_api.api.event.FluidloggableEvent;
import git.jbredwards.fluidlogged_api.api.util.FluidState;
import git.jbredwards.fluidlogged_api.api.util.FluidloggedUtils;
import git.jbredwards.fluidlogged_api.mod.asm.iface.IModdedWall;

import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockBanner;
import net.minecraft.block.BlockBasePressurePlate;
import net.minecraft.block.BlockBeacon;
import net.minecraft.block.BlockBrewingStand;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockDaylightDetector;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockDragonEgg;
import net.minecraft.block.BlockEnchantmentTable;
import net.minecraft.block.BlockEndPortalFrame;
import net.minecraft.block.BlockEndRod;
import net.minecraft.block.BlockEnderChest;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockFlowerPot;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockMobSpawner;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.BlockPistonExtension;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRedstoneDiode;
import net.minecraft.block.BlockRedstoneTorch;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.BlockSign;
import net.minecraft.block.BlockSkull;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.BlockTripWire;
import net.minecraft.block.BlockTripWireHook;
import net.minecraft.block.BlockWall;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.IFluidBlock;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.versioning.ArtifactVersion;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class WaterRules {

    private static final Class<?>[] SHAPES = {
            BlockStairs.class, BlockSlab.class, BlockWall.class, BlockFence.class, BlockTrapDoor.class, BlockSign.class,
            BlockFenceGate.class, BlockDoor.class, BlockButton.class, BlockBasePressurePlate.class,
    };

    static final Class<?>[] VANILLA_WET = {
            BlockStairs.class, BlockSlab.class, BlockWall.class, IModdedWall.class, BlockFence.class, BlockPane.class,
            BlockTrapDoor.class, BlockSign.class, BlockChest.class, BlockEnderChest.class, BlockLadder.class,
            BlockRailBase.class, BlockLeaves.class,
    };

    static final Class<?>[] VANILLA_DRY = {
            BlockDoor.class, BlockFenceGate.class, BlockButton.class, BlockBasePressurePlate.class, BlockAnvil.class,
            BlockBanner.class, BlockBeacon.class, BlockBrewingStand.class, BlockDaylightDetector.class,
            BlockDragonEgg.class, BlockEndPortalFrame.class, BlockEnchantmentTable.class, BlockEndRod.class,
            BlockFlowerPot.class, BlockLever.class, BlockPistonBase.class, BlockPistonExtension.class,
            BlockRedstoneDiode.class, BlockRedstoneTorch.class, BlockRedstoneWire.class, BlockSkull.class,
            BlockTripWireHook.class, BlockTripWire.class, BlockHopper.class, BlockMobSpawner.class,
    };

    private static final Map<String, Boolean> FAMILY = new ConcurrentHashMap<String, Boolean>();

    private WaterRules() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(WaterRules.class);
        // Water outside y 0-255 in Caves & Cliffs Backport's extended worlds (patch P20): sync its sections.
        SectionFluidStates.register();
    }

    private static volatile boolean flowOverridesPending;

    @SubscribeEvent
    public static void configsApplied(git.jbredwards.fluidlogged_api.api.event.FluidloggedAPIConfigsEvent.Apply event) {
        flowOverridesPending = true;
    }

    @SubscribeEvent
    public static void serverTick(net.minecraftforge.fml.common.gameevent.TickEvent.ServerTickEvent event) {
        Placer.clear();
        if (event.phase == net.minecraftforge.fml.common.gameevent.TickEvent.Phase.START && flowOverridesPending) {
            flowOverridesPending = false;
            clearFlowOverrides();
        }
    }

    public static void clearFlowOverrides() {
        int states = 0;
        for (Block block : net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS) {
            if (!(block instanceof Waterloggable)) {
                if (block instanceof BlockLeaves) {
                    // 26.x's leaves are full blocks: their water never flows out (canPassThroughWall), where Fluidlogged
                    // API's list lets it out of every side.
                    for (IBlockState state : block.getBlockState().getValidStates()) {
                        git.jbredwards.fluidlogged_api.mod.asm.iface.ICanFluidFlowHandler.Accessor.setOverride(state,
                                git.jbredwards.fluidlogged_api.mod.asm.iface.ICanFluidFlowHandler.NEVER_FLOW);
                        states++;
                    }
                }
                continue;
            }
            try {
                if (block.getClass().getMethod("waterFlowsThrough", IBlockState.class, net.minecraft.world.IBlockAccess.class,
                        net.minecraft.util.math.BlockPos.class, net.minecraft.util.EnumFacing.class).getDeclaringClass() == Waterloggable.class) {
                    continue;
                }
            } catch (NoSuchMethodException e) {
                continue;
            }
            for (IBlockState state : block.getBlockState().getValidStates()) {
                git.jbredwards.fluidlogged_api.mod.asm.iface.ICanFluidFlowHandler.Accessor.setOverride(state, null);
                states++;
            }
        }
        RetroFutureCore.LOGGER.debug("Waterlogging: {} states answer water flow themselves", states);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void fluidloggable(FluidloggableEvent event) {
        if (decide(event.state, event.fluidState, event.access, event.pos) == Boolean.FALSE) {
            event.setCanceled(true);
            event.setResult(Event.Result.DENY);
        } else if (isGroundRock(event.state.getBlock()) && !event.fluidState.isEmpty() && event.fluidState.isSource()
                && FluidloggedUtils.isCompatibleFluid(event.fluidState.getFluid(), FluidRegistry.WATER)) {
            event.setResult(Event.Result.ALLOW);
        }
    }

    static boolean isGroundRock(Block block) {
        return com.canoestudio.retrofuturecore.waterlog.builtin.Holders.isGroundRock(block);
    }

    @Nullable
    public static Boolean decide(IBlockState state, FluidState fluid) {
        return decide(state, fluid, null, null);
    }

    @Nullable
    public static Boolean decide(IBlockState state, FluidState fluid, @Nullable IBlockAccess access, @Nullable BlockPos pos) {
        Block block = state.getBlock();
        if (block instanceof Waterloggable) {
            if (fluid.isEmpty()) {
                return null;
            }
            if (!FluidloggedUtils.isCompatibleFluid(fluid.getFluid(), FluidRegistry.WATER)) {
                return Boolean.FALSE;
            }
            if (!fluid.isSource() && !((Waterloggable) block).acceptsFlowingWater(state)) {
                return Boolean.FALSE;
            }
            return null;
        }
        if (isFamily(block)) {
            return Boolean.FALSE;
        }
        CoreConfig.WaterloggingMode mode = CoreConfig.waterlogging.vanillaBlocks;
        if (mode == CoreConfig.WaterloggingMode.ALWAYS) {
            return null;
        }
        Boolean rule = vanilla(state, fluid);
        if (rule == Boolean.FALSE && mode == CoreConfig.WaterloggingMode.SNEAK && pos != null && isAny(block, VANILLA_DRY)
                && !fluid.isEmpty() && fluid.isSource() && FluidloggedUtils.isCompatibleFluid(fluid.getFluid(), FluidRegistry.WATER)
                && (Placer.sneakingAt(pos) || holdsWater(access, pos))) {
            return null;
        }
        return rule;
    }

    private static boolean holdsWater(@Nullable IBlockAccess access, BlockPos pos) {
        if (access == null) {
            return false;
        }
        Block here = access.getBlockState(pos).getBlock();
        if (here instanceof BlockLiquid || here instanceof IFluidBlock) {
            return false;
        }
        FluidState kept = FluidloggedUtils.getFluidState(access, pos);
        return !kept.isEmpty() && FluidloggedUtils.isCompatibleFluid(kept.getFluid(), FluidRegistry.WATER);
    }

    public static final class Placer {

        private static final ThreadLocal<BlockPos[]> AT = new ThreadLocal<BlockPos[]>();

        private Placer() {
        }

        public static boolean sneakingAt(BlockPos pos) {
            BlockPos[] at = AT.get();
            if (at == null) {
                return false;
            }
            for (BlockPos p : at) {
                if (p.equals(pos)) {
                    return true;
                }
            }
            return false;
        }

        static void set(EntityPlayer player, @Nullable BlockPos clicked, @Nullable EnumFacing face) {
            if (clicked == null || !player.isSneaking()) {
                AT.remove();
                return;
            }
            BlockPos placed = face == null ? clicked : clicked.offset(face);
            AT.set(new BlockPos[] {clicked.toImmutable(), placed.toImmutable(), placed.up().toImmutable(), clicked.up().toImmutable()});
        }

        static void clear() {
            AT.remove();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Placer.set(event.getEntityPlayer(), event.getPos(), event.getFace());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rightClickItem(PlayerInteractEvent.RightClickItem event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!player.isSneaking()) {
            Placer.clear();
            return;
        }
        RayTraceResult hit = ForgeHooks.rayTraceEyes(player, player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue() + 1);
        Placer.set(player, hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK ? hit.getBlockPos() : null, hit == null ? null : hit.sideHit);
    }

    @SubscribeEvent
    public static void worldTick(net.minecraftforge.fml.common.gameevent.TickEvent.WorldTickEvent event) {
        Placer.clear();
    }

    @SubscribeEvent
    public static void clientTick(net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent event) {
        Placer.clear();
    }

    @Nullable
    static Boolean vanilla(IBlockState state, FluidState fluid) {
        Block block = state.getBlock();
        if (block instanceof IFluidloggable) {
            return null;
        }
        if (isAny(block, VANILLA_DRY)) {
            return Boolean.FALSE;
        }
        if (!isAny(block, VANILLA_WET)) {
            return null;
        }
        if (block instanceof BlockSlab && ((BlockSlab) block).isDouble()) {
            return Boolean.FALSE;
        }
        if (fluid.isEmpty()) {
            return null;
        }
        if (!FluidloggedUtils.isCompatibleFluid(fluid.getFluid(), FluidRegistry.WATER) || !fluid.isSource()) {
            return Boolean.FALSE;
        }
        return null;
    }

    private static boolean isAny(Block block, Class<?>[] classes) {
        for (Class<?> c : classes) {
            if (c.isInstance(block)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isShape(Block block) {
        for (Class<?> shape : SHAPES) {
            if (shape.isInstance(block)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isFamily(Block block) {
        ResourceLocation name = block.getRegistryName();
        if (name == null) {
            return false;
        }
        String mod = name.getNamespace();
        Boolean known = FAMILY.get(mod);
        if (known == null) {
            known = requiresCore(mod);
            FAMILY.put(mod, known);
        }
        return known;
    }

    private static boolean requiresCore(String modId) {
        if (RetroFutureCore.MOD_ID.equals(modId)) {
            return true;
        }
        ModContainer mod = Loader.instance().getIndexedModList().get(modId);
        if (mod == null) {
            return false;
        }
        for (ArtifactVersion v : mod.getRequirements()) {
            if (RetroFutureCore.MOD_ID.equals(v.getLabel())) {
                return true;
            }
        }
        for (ArtifactVersion v : mod.getDependencies()) {
            if (RetroFutureCore.MOD_ID.equals(v.getLabel())) {
                return true;
            }
        }
        return false;
    }
}
