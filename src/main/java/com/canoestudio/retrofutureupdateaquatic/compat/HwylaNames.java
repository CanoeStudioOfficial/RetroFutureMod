package com.canoestudio.retrofutureupdateaquatic.compat;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofutureupdateaquatic.common.BlockUnderwater;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;
import mcp.mobius.waila.config.FormattingConfig;
import mcp.mobius.waila.utils.ModIdentification;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.event.FMLInterModComms;

import java.util.List;

/**
 * Hwyla (WAILA) names for kelp, seagrass and the other underwater blocks when they are water-material blocks (no
 * Fluidlogged API and RetroFutureCore's built-in waterlogging off). Hwyla's own block handler leaves out the name and
 * the mod name of any block whose material is a liquid, expecting its fluid handler to name it, so the box showed
 * the item's icon with no name. This adds both back, formatted as Hwyla formats a block's; with a solid material the
 * blocks are named by Hwyla itself and this adds nothing.
 *
 * <p>Registered by IMC, so nothing here loads without Hwyla.
 */
public final class HwylaNames implements IWailaDataProvider {

    private static final String MODID = "waila";

    private HwylaNames() {
    }

    /** From init. */
    public static void init() {
        if (ModIds.loaded(MODID)) {
            FMLInterModComms.sendMessage(MODID, "register", HwylaNames.class.getName() + ".register");
        }
    }

    /** Called by Hwyla. */
    public static void register(IWailaRegistrar registrar) {
        HwylaNames names = new HwylaNames();
        registrar.registerHeadProvider(names, BlockUnderwater.class);
        registrar.registerTailProvider(names, BlockUnderwater.class);
    }

    private static boolean unnamed(IWailaDataAccessor accessor, ItemStack stack) {
        return !stack.isEmpty() && accessor.getBlockState().getMaterial().isLiquid();
    }

    @Override
    public List<String> getWailaHead(ItemStack stack, List<String> tip, IWailaDataAccessor accessor, IWailaConfigHandler config) {
        if (unnamed(accessor, stack) && tip.isEmpty()) {
            tip.add("§r" + String.format(FormattingConfig.blockFormat, stack.getDisplayName()));
        }
        return tip;
    }

    @Override
    public List<String> getWailaTail(ItemStack stack, List<String> tip, IWailaDataAccessor accessor, IWailaConfigHandler config) {
        if (unnamed(accessor, stack)) {
            String mod = ModIdentification.nameFromStack(stack);
            if (mod != null && !mod.isEmpty()) {
                tip.add(String.format(FormattingConfig.modNameFormat, mod));
            }
        }
        return tip;
    }
}
