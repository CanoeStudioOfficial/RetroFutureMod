package com.canoestudio.retrofutureupdateaquatic.mechanics;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenMegaPineTree;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.SaplingGrowTreeEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Random;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class BlockChanges {

    private BlockChanges() {
    }

    public static void init() {
        if (infestedInstant()) {
            // setHardness keeps the resistance (3.75, 0.75 to explosions), as 1.13's strength(0.0F, 0.75F) has it.
            Blocks.MONSTER_EGG.setHardness(0.0F);
        }
    }

    public static boolean infestedInstant() {
        return ModConfig.mechanics.infestedBlocks
                && !com.canoestudio.retrofuturecore.presentation.Presentation.installedNewest().isAtLeast("1.17");
    }

    public static void preInit() {
        if (ModConfig.mechanics.liquidsSpreadOnUpdate) {
            Blocks.FLOWING_WATER.setTickRandomly(false);
            Blocks.FLOWING_LAVA.setTickRandomly(false);
        }
        MinecraftForge.TERRAIN_GEN_BUS.register(Saplings.class);
        // How Did We Get Here? asks for 1.13's three effects (RetroFutureCore 1.5.0's AllEffects edits the advancement);
        // each counts only while its stream registered it.
        for (String name : new String[] {"slow_falling", "conduit_power", "dolphins_grace"}) {
            final net.minecraft.util.ResourceLocation id = com.canoestudio.retrofutureupdateaquatic.common.VanillaIds.id(name);
            com.canoestudio.retrofuturecore.advancement.AllEffects.register(name,
                    () -> net.minecraftforge.fml.common.registry.ForgeRegistries.POTIONS.getValue(id));
        }
    }

    @SubscribeEvent
    public static void silkTouchSnow(BlockEvent.HarvestDropsEvent event) {
        IBlockState state = event.getState();
        EntityPlayer player = event.getHarvester();
        if (!ModConfig.mechanics.silkTouchSnow || state.getBlock() != Blocks.SNOW_LAYER || player == null || event.isSilkTouching()
                || EnchantmentHelper.getEnchantmentLevel(Enchantments.SILK_TOUCH, player.getHeldItemMainhand()) <= 0) {
            return;
        }
        event.getDrops().clear();
        event.getDrops().add(new ItemStack(Blocks.SNOW_LAYER, state.getValue(BlockSnow.LAYERS)));
        event.setDropChance(1.0F);
    }

    public static final class Saplings {

        private Saplings() {
        }

        @SubscribeEvent(priority = EventPriority.LOW)
        public static void bigSpruce(SaplingGrowTreeEvent event) {
            World world = event.getWorld();
            BlockPos pos = event.getPos();
            if (!ModConfig.mechanics.sprucePodzol || event.getResult() == Event.Result.DENY || world.isRemote || !spruce(world, pos)) {
                return;
            }
            // 1.12.2's BlockSapling.generateTree for spruce: the first 2 x 2 found, corner first.
            for (int i = 0; i >= -1; --i) {
                for (int j = 0; j >= -1; --j) {
                    BlockPos corner = pos.add(i, 0, j);
                    if (spruce(world, corner) && spruce(world, corner.east()) && spruce(world, corner.south())
                            && spruce(world, corner.south().east())) {
                        event.setResult(Event.Result.DENY);
                        grow(world, event.getRand(), corner);
                        return;
                    }
                }
            }
        }

        private static void grow(World world, Random rand, BlockPos corner) {
            IBlockState sapling = world.getBlockState(corner);
            BlockPos[] four = {corner, corner.east(), corner.south(), corner.south().east()};
            for (BlockPos p : four) {
                world.setBlockState(p, Blocks.AIR.getDefaultState(), 4);
            }
            WorldGenMegaPineTree tree = new WorldGenMegaPineTree(false, rand.nextBoolean());
            if (tree.generate(world, rand, corner)) {
                tree.generateSaplings(world, rand, corner);
            } else {
                for (BlockPos p : four) {
                    world.setBlockState(p, sapling, 4);
                }
            }
        }

        static boolean spruce(World world, BlockPos pos) {
            IBlockState state = world.getBlockState(pos);
            return state.getBlock() == Blocks.SAPLING && state.getValue(BlockSapling.TYPE) == BlockPlanks.EnumType.SPRUCE;
        }
    }
}
