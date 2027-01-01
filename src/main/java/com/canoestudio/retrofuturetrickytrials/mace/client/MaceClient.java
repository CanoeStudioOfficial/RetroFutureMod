package com.canoestudio.retrofuturetrickytrials.mace.client;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.client.PackOverrides;
import com.canoestudio.retrofuturetrickytrials.mace.MaceContent;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nullable;
import javax.vecmath.Matrix4f;
import java.util.List;

/**
 * The mace in first person with Item My Hold - Reforged. Its pose for a weapon (and the original mod's: a mace is a
 * weapon with an attack damage, held as the swords and tools are) is made for vanilla's handheld transform. The
 * mace's own first-person display (scale 0.9, moved to the middle) was made for the plain hand, and under that pose
 * the head filled the screen, off to the right. With the mod installed the mace takes an iron sword's first-person
 * transform, so it is held as the swords, pickaxes and other tools are. Without it nothing changes, and a resource
 * pack's own {@code mace.json} or {@code handheld_mace.json} keeps the display it was written with.
 */
public final class MaceClient {

    private MaceClient() {
    }

    public static void init() {
        if (MaceContent.enabled() && ModIds.loaded("itemmyholdreforged")) {
            MinecraftForge.EVENT_BUS.register(new MaceClient());
        }
    }

    @SubscribeEvent
    public void bakeModels(ModelBakeEvent event) {
        ModelResourceLocation key = new ModelResourceLocation(RetroFutureTrickyTrials.MOD_ID + ":mace", "inventory");
        IBakedModel mace = event.getModelRegistry().getObject(key);
        if (PackOverrides.replaced("models/item/mace.json") || PackOverrides.replaced("models/item/handheld_mace.json")) {
            return;
        }
        if (mace != null) {
            event.getModelRegistry().putObject(key, new AsTool(mace));
        }
    }

    static final class AsTool implements IBakedModel {
        private final IBakedModel mace;

        AsTool(IBakedModel mace) {
            this.mace = mace;
        }

        @Override
        public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType type) {
            if (type == ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND
                    || type == ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND) {
                try {
                    IBakedModel sword = Minecraft.getMinecraft().getRenderItem().getItemModelMesher()
                            .getItemModel(new ItemStack(Items.IRON_SWORD));
                    if (sword != null) {
                        Pair<? extends IBakedModel, Matrix4f> tool = sword.handlePerspective(type);
                        return Pair.of(this.mace, tool.getRight());
                    }
                } catch (RuntimeException e) {
                    // fall through to the mace's own display
                }
            }
            return Pair.of(this, this.mace.handlePerspective(type).getRight());
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
            return this.mace.getQuads(state, side, rand);
        }

        @Override
        public boolean isAmbientOcclusion() {
            return this.mace.isAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return this.mace.isGui3d();
        }

        @Override
        public boolean isBuiltInRenderer() {
            return this.mace.isBuiltInRenderer();
        }

        @Override
        public TextureAtlasSprite getParticleTexture() {
            return this.mace.getParticleTexture();
        }

        @SuppressWarnings("deprecation")
        @Override
        public ItemCameraTransforms getItemCameraTransforms() {
            return this.mace.getItemCameraTransforms();
        }

        @Override
        public ItemOverrideList getOverrides() {
            return this.mace.getOverrides();
        }
    }
}
