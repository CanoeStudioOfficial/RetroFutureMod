package com.canoestudio.retrofuturenetherupdate.changes;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.util.IdentityHashMap;
import java.util.Map;

public final class HoeTool {

    public static final String HOE = "hoe";

    private static final String[] OTHER_MODS = {
            Owners.UPDATE_AQUATIC + ":dried_kelp_block",
            "futuremc:warped_wart_block",
            "futuremc:shroomlight",
    };

    private static final Map<Item, Hoe> HOES = new IdentityHashMap<Item, Hoe>();

    HoeTool() {
    }

    static void init() {
        Block[] vanilla = {Blocks.LEAVES, Blocks.LEAVES2, Blocks.HAY_BLOCK, Blocks.NETHER_WART_BLOCK, Blocks.SPONGE};
        for (Block block : vanilla) {
            block.setHarvestLevel(HOE, 0);
        }
        int others = 0;
        for (String id : OTHER_MODS) {
            Block block = Owners.first(id);
            if (block != null && untooled(block)) {
                block.setHarvestLevel(HOE, 0);
                others++;
            }
        }
        for (Block block : ForgeRegistries.BLOCKS) {
            if (block instanceof BlockLeaves && untooled(block)) {
                block.setHarvestLevel(HOE, 0);
                others++;
            }
        }
        int hoes = 0;
        for (Item item : ForgeRegistries.ITEMS) {
            if (item instanceof ItemHoe) {
                Hoe hoe = hoe(item);
                if (hoe.material != null && item.getToolClasses(new ItemStack(item)).isEmpty()) {
                    item.setHarvestLevel(HOE, hoe.material.getHarvestLevel());
                }
                hoes++;
            }
        }
        RetroFutureNetherUpdate.LOGGER.info("Hoes are the tool for {} vanilla and {} other blocks; {} hoe items.", vanilla.length, others, hoes);
    }

    private static boolean untooled(Block block) {
        return block.getHarvestTool(block.getDefaultState()) == null;
    }

    public static boolean effective(IBlockState state) {
        return state.getBlock().isToolEffective(HOE, state);
    }

    public static float efficiency(Item item) {
        Hoe hoe = item instanceof ItemHoe ? hoe(item) : null;
        return hoe == null || hoe.material == null ? 1.0F : hoe.material.getEfficiency();
    }

    @SubscribeEvent
    public void digSpeed(PlayerEvent.BreakSpeed event) {
        EntityPlayer player = event.getEntityPlayer();
        ItemStack stack = player.getHeldItemMainhand();
        IBlockState state = event.getState();
        // A hoe of another mod that already digs faster here keeps its own speed.
        if (!(stack.getItem() instanceof ItemHoe) || !effective(state) || stack.getDestroySpeed(state) > 1.0F) {
            return;
        }
        float speed = efficiency(stack.getItem());
        if (speed <= 1.0F) {
            return;
        }
        int level = EnchantmentHelper.getEfficiencyModifier(player);
        if (level > 0) {
            speed += level * level + 1;
        }
        event.setNewSpeed(event.getNewSpeed() * speed);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void broke(BlockEvent.BreakEvent event) {
        EntityPlayer player = event.getPlayer();
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        ItemStack stack = player.getHeldItemMainhand();
        if (world.isRemote || !(stack.getItem() instanceof ItemHoe) || hoe(stack.getItem()).ownMining
                || event.getState().getBlockHardness(world, pos) == 0.0F) {
            return;
        }
        // Creative players take no damage: damageItem checks that.
        stack.damageItem(1, player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void hit(LivingHurtEvent event) {
        if (!"player".equals(event.getSource().getDamageType())) {
            return;
        }
        Entity source = event.getSource().getTrueSource();
        if (!(source instanceof EntityPlayer) || event.getSource().getImmediateSource() != source
                || ((EntityPlayer) source).world.isRemote) {
            return;
        }
        EntityLivingBase player = (EntityLivingBase) source;
        ItemStack stack = player.getHeldItemMainhand();
        if (stack.getItem() instanceof ItemHoe && !hoe(stack.getItem()).ownHitting) {
            stack.damageItem(1, player);
        }
    }

    private static Hoe hoe(Item item) {
        Hoe hoe = HOES.get(item);
        if (hoe == null) {
            hoe = new Hoe(item);
            HOES.put(item, hoe);
        }
        return hoe;
    }

    private static final class Hoe {
        final Item.ToolMaterial material;
        final boolean ownMining;
        final boolean ownHitting;

        Hoe(Item item) {
            Item.ToolMaterial found = null;
            try {
                found = ReflectionHelper.getPrivateValue(ItemHoe.class, (ItemHoe) item, "toolMaterial", "field_77843_a");
            } catch (RuntimeException e) {
                RetroFutureNetherUpdate.LOGGER.warn("Could not read the material of hoe {}; it digs at hand speed.", item.getRegistryName(), e);
            }
            this.material = found;
            this.ownMining = overrides(item.getClass(), "onBlockDestroyed", "func_179218_a",
                    ItemStack.class, World.class, IBlockState.class, BlockPos.class, EntityLivingBase.class);
            this.ownHitting = overrides(item.getClass(), "hitEntity", "func_77644_a",
                    ItemStack.class, EntityLivingBase.class, EntityLivingBase.class);
        }

        private static boolean overrides(Class<?> cls, String mcp, String srg, Class<?>... params) {
            for (Class<?> c = cls; c != null && c != ItemHoe.class; c = c.getSuperclass()) {
                for (String name : new String[]{mcp, srg}) {
                    try {
                        c.getDeclaredMethod(name, params);
                        return true;
                    } catch (NoSuchMethodException ignored) {
                        // not here
                    } catch (LinkageError e) {
                        return false;
                    }
                }
            }
            return false;
        }
    }
}
