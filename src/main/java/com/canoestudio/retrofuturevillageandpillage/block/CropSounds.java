package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.BlockStem;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class CropSounds {

    private static final Map<Block, SoundType> CHANGED = new IdentityHashMap<Block, SoundType>();

    private CropSounds() {
    }

    public static void apply() {
        if (!ModConfig.sounds.cropSounds) {
            return;
        }

        // Built here rather than as constants: the sound events only exist once the registry event
        // has run, and a SoundType holding null would play nothing.
        SoundType crop = new SoundType(1.0F, 1.0F, ModSounds.cropBreak, SoundEvents.BLOCK_GRASS_STEP,
                ModSounds.cropPlant, SoundEvents.BLOCK_GRASS_HIT, SoundEvents.BLOCK_GRASS_FALL);
        SoundType stem = new SoundType(1.0F, 1.0F, SoundEvents.BLOCK_WOOD_BREAK, SoundEvents.BLOCK_WOOD_STEP,
                ModSounds.cropPlant, SoundEvents.BLOCK_WOOD_HIT, SoundEvents.BLOCK_WOOD_FALL);
        SoundType netherWart = new SoundType(1.0F, 1.0F, ModSounds.netherWartBreak, SoundEvents.BLOCK_STONE_STEP,
                ModSounds.netherWartPlant, SoundEvents.BLOCK_STONE_HIT, SoundEvents.BLOCK_STONE_FALL);

        Field field;
        try {
            field = ReflectionHelper.findField(Block.class, "blockSoundType", "field_149762_H");
        } catch (RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not reach the block sound field; crops keep 1.12.2's sounds.", e);
            return;
        }

        for (Block block : ForgeRegistries.BLOCKS) {
            SoundType current;
            try {
                current = (SoundType) field.get(block);
            } catch (IllegalAccessException e) {
                continue;
            }

            SoundType replacement = null;
            // 1.12.2 never gives nether wart a sound type, so it breaks with the default stone sound.
            if (block instanceof BlockNetherWart && (current == SoundType.STONE || current == SoundType.PLANT)) {
                replacement = netherWart;
            } else if (block instanceof BlockStem && (current == SoundType.WOOD || current == SoundType.PLANT)) {
                replacement = stem;
            } else if (block instanceof BlockCrops && current == SoundType.PLANT) {
                replacement = crop;
            }

            if (replacement != null) {
                try {
                    field.set(block, replacement);
                    CHANGED.put(block, replacement);
                } catch (IllegalAccessException e) {
                    // Leave this one as it was.
                }
            }
        }

        RetroFutureVillageAndPillage.LOGGER.info("Gave {} crop blocks 1.14's crop sounds.", CHANGED.size());
    }

    public static boolean hasCropSound(Block block) {
        return CHANGED.containsKey(block);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.PlaceEvent event) {
        IBlockState placed = event.getPlacedBlock();
        if (!hasCropSound(placed.getBlock())) {
            return;
        }

        EntityPlayer player = event.getPlayer();
        ItemStack held = player == null ? ItemStack.EMPTY : player.getHeldItem(event.getHand());
        if (held.getItem() instanceof ItemBlock) {
            return;
        }

        // What a block item plays its place sound at.
        SoundType type = CHANGED.get(placed.getBlock());
        event.getWorld().playSound(null, event.getPos(), type.getPlaceSound(), SoundCategory.BLOCKS,
                (type.getVolume() + 1.0F) / 2.0F, type.getPitch() * 0.8F);
    }

    public static void playVillagerPlant(World world, BlockPos pos) {
        SoundType type = CHANGED.get(world.getBlockState(pos).getBlock());
        if (type != null) {
            world.playSound(null, pos, type.getPlaceSound(), SoundCategory.BLOCKS, 1.0F, 1.0F);
        }
    }
}
