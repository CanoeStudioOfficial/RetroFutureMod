package com.canoestudio.retrofuturetrailsandtales.sign.client;

import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.wood.SignTile;
import com.canoestudio.retrofuturetrailsandtales.sign.SignsContent;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiEditSign;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class SignClient {

    private SignClient() {
    }

    public static void init() {
        if (SignsContent.enabled()) {
            MinecraftForge.EVENT_BUS.register(new SignClient());
            MinecraftForge.EVENT_BUS.register(new WaxParticles());
        }
    }

    public static void postInit() {
        if (!SignsContent.enabled()) {
            return;
        }
        StandardSignRenderer standard = new StandardSignRenderer();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntitySign.class, standard);
        bind(SignTile.class, standard);
        try {
            Class<?> theirs = Class.forName("com.canoestudio.villagerbackport.building.TileEntityWoodSign", false,
                    SignClient.class.getClassLoader());
            if (TileEntitySign.class.isAssignableFrom(theirs)) {
                bind(theirs.asSubclass(TileEntitySign.class), standard);
            }
        } catch (ClassNotFoundException absent) {
            // Village & Pillage is not installed.
        }
        ClientRegistry.bindTileEntitySpecialRenderer(com.canoestudio.retrofuturetrailsandtales.hangingsign.TileHangingSign.class,
                new HangingSignSidesRenderer());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void bind(Class<? extends TileEntitySign> type, TileEntitySpecialRenderer<TileEntitySign> renderer) {
        ClientRegistry.bindTileEntitySpecialRenderer((Class) type, (TileEntitySpecialRenderer) renderer);
    }

    public static void open(final BlockPos pos, final boolean front) {
        final Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.world == null) {
                return;
            }
            TileEntity tile = mc.world.getTileEntity(pos);
            if (tile instanceof TileEntitySign) {
                mc.displayGuiScreen(new SignEditScreen((TileEntitySign) tile, front));
            }
        });
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (event.getGui() != null && event.getGui().getClass() == GuiEditSign.class) {
            try {
                TileEntitySign sign = ObfuscationReflectionHelper.getPrivateValue(GuiEditSign.class,
                        (GuiEditSign) event.getGui(), "field_146848_f");
                if (sign != null) {
                    event.setGui(new SignEditScreen(sign, true));
                }
            } catch (RuntimeException e) {
                RetroFutureTrailsAndTales.LOGGER.warn("Could not swap vanilla's sign editor for 1.20's", e);
            }
        }
    }

    private static boolean wrapped;

    @SubscribeEvent
    public void onClientTick(net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent event) {
        if (!wrapped && event.phase == net.minecraftforge.fml.common.gameevent.TickEvent.Phase.START) {
            wrapped = true;
            OtherSignRenderer.wrapAll();
        }
    }
}
