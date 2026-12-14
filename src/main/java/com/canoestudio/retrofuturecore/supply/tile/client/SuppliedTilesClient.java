package com.canoestudio.retrofuturecore.supply.tile.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.supply.SuppliedBlocks;
import com.canoestudio.retrofuturecore.supply.tile.SuppliedArchaeology;
import com.canoestudio.retrofuturecore.supply.tile.SuppliedContainers;
import com.canoestudio.retrofuturecore.supply.tile.SuppliedFurniture;
import com.canoestudio.retrofuturecore.supply.tile.SuppliedLights;
import com.canoestudio.retrofuturecore.supply.tile.SuppliedSigns;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleFlame;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID, value = Side.CLIENT)
public final class SuppliedTilesClient {

    private static TextureAtlasSprite soulFlame;
    private static TextureAtlasSprite copperFlame;

    private SuppliedTilesClient() {
    }

    @SubscribeEvent
    public static void models(ModelRegistryEvent event) {
        ClientRegistry.bindTileEntitySpecialRenderer(SuppliedSigns.Tile.class, new SignTextRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(SuppliedContainers.CopperChestTile.class, new SuppliedTileRenderers.CopperChest());
        ClientRegistry.bindTileEntitySpecialRenderer(SuppliedArchaeology.PotTile.class, new SuppliedTileRenderers.Pot());
        ClientRegistry.bindTileEntitySpecialRenderer(SuppliedFurniture.BellTile.class, new SuppliedTileRenderers.Bell());
        ClientRegistry.bindTileEntitySpecialRenderer(SuppliedFurniture.LecternTile.class, new SuppliedTileRenderers.LecternBook());
        ClientRegistry.bindTileEntitySpecialRenderer(SuppliedFurniture.ShelfTile.class, new SuppliedTileRenderers.Shelf());
        SuppliedTileRenderers.Items items = new SuppliedTileRenderers.Items();
        for (Block block : SuppliedBlocks.blocks().values()) {
            if (block instanceof SuppliedFurniture.Lectern) {
                ModelLoader.setCustomStateMapper(block, new StateMap.Builder()
                        .ignore(SuppliedFurniture.Lectern.HAS_BOOK, SuppliedFurniture.Lectern.POWERED).build());
            } else if (block instanceof SuppliedLights.SoulCampfire) {
                ModelLoader.setCustomStateMapper(block, new StateMap.Builder()
                        .ignore(com.canoestudio.retrofuturecore.shared.campfire.BlockCampfire.SIGNAL_FIRE).build());
            } else if (block instanceof SuppliedContainers.CopperChest || block instanceof SuppliedArchaeology.Pot) {
                ModelResourceLocation one = new ModelResourceLocation(block.getRegistryName(), "normal");
                ModelLoader.setCustomStateMapper(block, new StateMapperBase() {
                    @Override
                    protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                        return one;
                    }
                });
                Item item = SuppliedBlocks.itemOf(block);
                if (item != null && item != net.minecraft.init.Items.AIR) {
                    item.setTileEntityItemStackRenderer(items);
                }
            }
        }
    }

    @SubscribeEvent
    public static void stitch(TextureStitchEvent.Pre event) {
        if (event.getMap() == Minecraft.getMinecraft().getTextureMapBlocks()) {
            soulFlame = event.getMap().registerSprite(new ResourceLocation(RetroFutureCore.MOD_ID, "particle/modern/soul_fire_flame"));
            copperFlame = event.getMap().registerSprite(new ResourceLocation(RetroFutureCore.MOD_ID, "particle/modern/copper_fire_flame"));
        }
    }

    public static void flame(World world, double x, double y, double z, boolean soul) {
        TextureAtlasSprite sprite = soul ? soulFlame : copperFlame;
        if (sprite == null) {
            return;
        }
        Minecraft.getMinecraft().effectRenderer.addEffect(new Flame(world, x, y, z, sprite));
    }

    private static final class Flame extends ParticleFlame {
        private TextureAtlasSprite sprite;

        Flame(World world, double x, double y, double z, TextureAtlasSprite sprite) {
            super(world, x, y, z, 0.0D, 0.0D, 0.0D);
            this.sprite = sprite;
            setParticleTexture(sprite);
        }

        @Override
        public int getFXLayer() {
            return this.sprite == null ? 0 : 1;
        }
    }
}
