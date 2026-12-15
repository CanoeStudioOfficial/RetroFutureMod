package com.canoestudio.retrofuturetrailsandtales.heads;

import com.canoestudio.retrofuturecore.gameevent.GameEvent;
import com.canoestudio.retrofuturetrailsandtales.common.Vibrations;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityNote;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class NoteBlockHeads {

    private static final Map<World, Map<BlockPos, Boolean>> TRACKED = new WeakHashMap<World, Map<BlockPos, Boolean>>();
    private static final Map<World, Set<BlockPos>> PENDING = new WeakHashMap<World, Set<BlockPos>>();

    private NoteBlockHeads() {
    }

    // --- what plays ------------------------------------------------------------------------------

    public static boolean isHead(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.SKULL || (HeadsContent.head != null && block == HeadsContent.head);
    }

    @Nullable
    public static SoundEvent soundFor(World world, BlockPos notePos) {
        BlockPos up = notePos.up();
        IBlockState state = world.getBlockState(up);
        if (HeadsContent.head != null && state.getBlock() == HeadsContent.head) {
            return HeadsContent.IMITATE_PIGLIN;
        }
        if (state.getBlock() != Blocks.SKULL) {
            return null;
        }
        TileEntity tile = world.getTileEntity(up);
        if (!(tile instanceof TileEntitySkull)) {
            return null;
        }
        switch (((TileEntitySkull) tile).getSkullType()) {
            case 0:
                return HeadsContent.IMITATE_SKELETON;
            case 1:
                return HeadsContent.IMITATE_WITHER_SKELETON;
            case 2:
                return HeadsContent.IMITATE_ZOMBIE;
            case 4:
                return HeadsContent.IMITATE_CREEPER;
            case 5:
                return HeadsContent.IMITATE_ENDER_DRAGON;
            default:
                // The player head (3): the sound its data names (note_block_sound), which RetroFutureCore keeps with it.
                String own = tile.getTileData().getCompoundTag("retrofuturecore:kept").getString("note_block_sound");
                return own.isEmpty() ? null : SoundEvent.REGISTRY.getObject(new net.minecraft.util.ResourceLocation(own));
        }
    }

    public static boolean hasHead(World world, BlockPos notePos) {
        return world.getBlockState(notePos).getBlock() == Blocks.NOTEBLOCK && isHead(world.getBlockState(notePos.up()));
    }

    public static boolean play(World world, BlockPos notePos) {
        return play(world, notePos, null);
    }

    public static boolean play(World world, BlockPos notePos, @Nullable net.minecraft.entity.Entity player) {
        Vibrations.block(world, GameEvent.NOTE_BLOCK_PLAY, notePos, player);
        SoundEvent sound = soundFor(world, notePos);
        if (sound == null) {
            return false;
        }
        world.playSound(null, notePos.getX() + 0.5D, notePos.getY() + 0.5D, notePos.getZ() + 0.5D, sound,
                SoundCategory.RECORDS, 3.0F, 1.0F);
        return true;
    }

    public static boolean isHeadItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item == Items.SKULL || (HeadsContent.headItem != null && item == HeadsContent.headItem);
    }

    // --- players ---------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        if (world.getBlockState(pos).getBlock() != Blocks.NOTEBLOCK) {
            return;
        }
        if (event.getFace() == EnumFacing.UP && isHeadItem(event.getItemStack())) {
            // The head goes on top; the note block is not used (1.20's SKIP_DEFAULT_BLOCK_INTERACTION).
            event.setUseBlock(Event.Result.DENY);
            return;
        }
        if (world.isRemote || event.getHand() != EnumHand.MAIN_HAND || event.getUseBlock() == Event.Result.DENY
                || !isHead(world.getBlockState(pos.up())) || !activates(event.getEntityPlayer())) {
            return;
        }
        // Vanilla still tunes it (as 1.20's use does), then its own note stays silent under a block.
        play(world, pos, event.getEntityPlayer());
    }

    static boolean activates(EntityPlayer player) {
        if (!player.isSneaking()) {
            return true;
        }
        ItemStack main = player.getHeldItemMainhand();
        ItemStack off = player.getHeldItemOffhand();
        return main.doesSneakBypassUse(player.world, BlockPos.ORIGIN, player)
                && off.doesSneakBypassUse(player.world, BlockPos.ORIGIN, player);
    }

    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        World world = event.getWorld();
        if (world.isRemote || event.getUseBlock() == Event.Result.DENY || event.getEntityPlayer().capabilities.isCreativeMode) {
            return;
        }
        BlockPos pos = event.getPos();
        if (hasHead(world, pos)) {
            play(world, pos, event.getEntityPlayer());
        }
    }

    // --- redstone --------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onPlace(BlockEvent.PlaceEvent event) {
        World world = event.getWorld();
        if (world.isRemote) {
            return;
        }
        BlockPos pos = event.getPos();
        Block placed = event.getPlacedBlock().getBlock();
        if (isHead(event.getPlacedBlock())) {
            pending(world).add(pos.down());
        } else if (placed == Blocks.NOTEBLOCK) {
            pending(world).add(pos);
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote) {
            return;
        }
        Chunk chunk = event.getChunk();
        for (Map.Entry<BlockPos, TileEntity> e : chunk.getTileEntityMap().entrySet()) {
            BlockPos pos = e.getKey();
            if (e.getValue() instanceof TileEntityNote && pos.getY() < 255 && isHead(chunk.getBlockState(pos.up()))) {
                pending(world).add(pos);
            }
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        World world = event.getWorld();
        Map<BlockPos, Boolean> tracked = TRACKED.get(world);
        Set<BlockPos> pending = PENDING.get(world);
        ChunkPos chunk = event.getChunk().getPos();
        if (tracked != null) {
            tracked.keySet().removeIf(p -> (p.getX() >> 4) == chunk.x && (p.getZ() >> 4) == chunk.z);
        }
        if (pending != null) {
            pending.removeIf(p -> (p.getX() >> 4) == chunk.x && (p.getZ() >> 4) == chunk.z);
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        TRACKED.remove(event.getWorld());
        PENDING.remove(event.getWorld());
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }
        tick(event.world);
    }

    public static void tick(World world) {
        Set<BlockPos> pending = PENDING.get(world);
        Map<BlockPos, Boolean> tracked = TRACKED.get(world);
        if (pending != null && !pending.isEmpty()) {
            if (tracked == null) {
                tracked = new HashMap<BlockPos, Boolean>();
                TRACKED.put(world, tracked);
            }
            for (BlockPos pos : pending) {
                if (!tracked.containsKey(pos) && world.isBlockLoaded(pos) && hasHead(world, pos)) {
                    // Whatever power it has now is not an edge: a head placed on a powered block is silent.
                    tracked.put(pos, world.isBlockPowered(pos));
                }
            }
            pending.clear();
        }
        if (tracked == null || tracked.isEmpty()) {
            return;
        }
        for (Iterator<Map.Entry<BlockPos, Boolean>> it = tracked.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Boolean> e = it.next();
            BlockPos pos = e.getKey();
            if (!world.isBlockLoaded(pos) || !hasHead(world, pos)) {
                it.remove();
                continue;
            }
            boolean powered = world.isBlockPowered(pos);
            if (powered && !e.getValue()) {
                play(world, pos);
            }
            e.setValue(powered);
        }
    }

    private static Set<BlockPos> pending(World world) {
        Set<BlockPos> set = PENDING.get(world);
        if (set == null) {
            set = new HashSet<BlockPos>();
            PENDING.put(world, set);
        }
        return set;
    }

    @Nullable
    public static Boolean trackedPower(World world, BlockPos pos) {
        Map<BlockPos, Boolean> tracked = TRACKED.get(world);
        return tracked == null ? null : tracked.get(pos);
    }
}
