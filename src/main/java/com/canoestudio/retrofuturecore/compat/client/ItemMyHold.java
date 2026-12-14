package com.canoestudio.retrofuturecore.compat.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@SideOnly(Side.CLIENT)
public final class ItemMyHold {

    static final String MOD_ID = "itemmyholdreforged";
    private static final String CONFIG = "de.bene2212.holdmyitems.config.HoldMyItemsConfig";
    private static final Set<String> FACES = new HashSet<String>(Arrays.asList("north", "south", "east", "west", "up", "down"));

    private final Field list;
    private final Map<Item, Boolean> asItem = new IdentityHashMap<Item, Boolean>();

    private ItemMyHold(Field list) {
        this.list = list;
    }

    public static void init() {
        if (!Loader.isModLoaded(MOD_ID)) {
            return;
        }
        try {
            Field list = Class.forName(CONFIG).getField("renderBlockAsItem");
            MinecraftForge.EVENT_BUS.register(new ItemMyHold(list));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            RetroFutureCore.LOGGER.warn("Item My Hold - Reforged is installed but its renderBlockAsItem list was not "
                    + "found; multiface blocks such as the resin clump, and the straw bed, are held as one block state.", e);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderHand(RenderSpecificHandEvent event) {
        ItemStack stack = event.getItemStack();
        Item item = stack.getItem();
        if (!(item instanceof ItemBlock) || !ItemMyHoldHooks.ours(item.getClass())) {
            return;
        }
        Boolean known = this.asItem.get(item);
        if (known == null) {
            known = heldAsItem((ItemBlock) item, stack);
            this.asItem.put(item, known);
        }
        ResourceLocation id = item.getRegistryName();
        if (!known || id == null) {
            return;
        }
        try {
            @SuppressWarnings("unchecked")
            Set<String> skip = (Set<String>) this.list.get(null);
            // Item My Hold lower-cases ids before it looks them up.
            String key = id.toString().toLowerCase(Locale.ROOT);
            if (skip != null && !skip.contains(key)) {
                skip.add(key);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // A changed Item My Hold: leave its drawing alone.
        }
    }

    static boolean heldAsItem(ItemBlock item, ItemStack stack) {
        Block block = item.getBlock();
        if (!ItemMyHoldHooks.ours(block.getClass())) {
            return false;
        }
        IBlockState state = block.getDefaultState();
        if (block instanceof BlockBed || state.getPropertyKeys().contains(BlockBed.PART)) {
            return true;
        }
        int faces = 0;
        for (IProperty<?> p : state.getPropertyKeys()) {
            if (p instanceof PropertyBool && FACES.contains(p.getName())) {
                faces++;
            }
        }
        // Four or more: the resin clump (split over four blocks, four sides each), glow lichen, vines. Fences and walls
        // have four too but a 3D item model; bars and panes with a flat one go the way Item My Hold takes vanilla's.
        if (faces < 4) {
            return false;
        }
        IBakedModel model = Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getItemModel(stack);
        return model != null && !model.isGui3d() && !model.isBuiltInRenderer();
    }
}
