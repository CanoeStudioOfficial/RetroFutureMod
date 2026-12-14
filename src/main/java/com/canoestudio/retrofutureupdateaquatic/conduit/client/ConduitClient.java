package com.canoestudio.retrofutureupdateaquatic.conduit.client;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.conduit.BlockConduit;
import com.canoestudio.retrofutureupdateaquatic.conduit.ConduitContent;
import com.canoestudio.retrofutureupdateaquatic.conduit.TileEntityConduit;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

import javax.annotation.Nullable;
import java.util.Map;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID, value = Side.CLIENT)
public final class ConduitClient {

    private static final ResourceLocation NAUTILUS = new ResourceLocation(RetroFutureUpdateAquatic.MOD_ID, "particle/nautilus");
    private static final ResourceLocation EFFECT_ICON = new ResourceLocation(RetroFutureUpdateAquatic.MOD_ID,
            "textures/mob_effect/conduit_power.png");

    @Nullable
    private static PotionEffect borrowed;
    @Nullable
    private static EntityPlayerSP borrower;

    private ConduitClient() {
    }

    @SubscribeEvent
    public static void models(ModelRegistryEvent event) {
        BlockConduit conduit = ConduitContent.conduit();
        if (conduit == null) {
            return;
        }
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityConduit.class, new RenderConduit());
        Item.getItemFromBlock(conduit).setTileEntityItemStackRenderer(new TileEntityItemStackRenderer() {
            private final TileEntityConduit shown = new TileEntityConduit();

            @Override
            public void renderByItem(ItemStack stack) {
                TileEntityRendererDispatcher.instance.render(this.shown, 0.0D, 0.0D, 0.0D, 0.0F);
            }
        });
    }

    @SubscribeEvent
    public static void stitch(TextureStitchEvent.Pre event) {
        if (ConduitContent.enabled()) {
            event.getMap().registerSprite(NAUTILUS);
        }
    }

    public static void nautilus(World world, double x, double y, double z, double dx, double dy, double dz) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (view == null || mc.effectRenderer == null || view.getDistanceSq(x, y, z) > 1024.0D) {
            return;
        }
        int setting = mc.gameSettings.particleSetting;
        if (setting == 1 && world.rand.nextInt(3) == 0) {
            setting = 2;
        }
        if (setting > 1) {
            return;
        }
        TextureAtlasSprite sprite = mc.getTextureMapBlocks().getAtlasSprite(NAUTILUS.toString());
        mc.effectRenderer.addEffect(new ParticleNautilus(world, x, y, z, dx, dy, dz, sprite));
    }

    public static void drawEffectIcon(int x, int y, float alpha) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.getTextureManager().bindTexture(EFFECT_ICON);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 18, 18, 18, 18);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(GuiContainer.INVENTORY_BACKGROUND);
    }

    // ------------------------------------------------------------------------------------------
    // Seeing underwater
    // ------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void frame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            lend();
        } else {
            giveBack();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void hud(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) {
            giveBack();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void screen(GuiScreenEvent.DrawScreenEvent.Pre event) {
        giveBack();
    }

    public static boolean seesUnderwater(EntityPlayerSP player) {
        return player.isPotionActive(ConduitContent.CONDUIT_POWER) && !player.isPotionActive(MobEffects.NIGHT_VISION)
                && player.isInsideOfMaterial(Material.WATER);
    }

    private static void lend() {
        giveBack();
        if (!ConduitContent.enabled()) {
            return;
        }
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null || !seesUnderwater(player)) {
            return;
        }
        // Over 200 ticks left, vanilla's Night Vision brightness is a steady 1.
        borrowed = new PotionEffect(MobEffects.NIGHT_VISION, 1000, 0, true, false);
        borrower = player;
        player.getActivePotionMap().put(MobEffects.NIGHT_VISION, borrowed);
    }

    private static void giveBack() {
        if (borrowed == null) {
            return;
        }
        Map<Potion, PotionEffect> map = borrower.getActivePotionMap();
        if (map.get(MobEffects.NIGHT_VISION) == borrowed) {
            map.remove(MobEffects.NIGHT_VISION);
        }
        borrowed = null;
        borrower = null;
    }
}
