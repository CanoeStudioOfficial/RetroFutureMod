package com.canoestudio.retrofuturetrickytrials.resin.client;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.resin.BlockResinClump;
import com.canoestudio.retrofuturetrickytrials.resin.ResinContent;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Resin clumps drawn flat on set-in bark ({@link com.canoestudio.retrofuturetrickytrials.resin.ResinBark}): each face of
 * a clump is moved its inset ({@link BlockResinClump#INSETS}) back toward the wood it rests on, so a clump on a thick
 * Dynamic Trees trunk lies on the bark, not out at the block's edge. A clump on a full face (every vanilla one) has no
 * inset and is drawn as before. Only the four clump blocks' own model locations are wrapped (VintageFix bakes each one
 * it is asked for).
 */
public final class ResinClient {

    private ResinClient() {
    }

    public static void init() {
        if (ResinContent.enabled()) {
            MinecraftForge.EVENT_BUS.register(new ResinClient());
        }
    }

    @SubscribeEvent
    public void bakeModels(ModelBakeEvent event) {
        Map<IBakedModel, IBakedModel> wrapped = new IdentityHashMap<IBakedModel, IBakedModel>();
        int keys = 0;
        for (String name : BlockResinClump.NAMES) {
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(RetroFutureTrickyTrials.MOD_ID, name));
            if (!(block instanceof BlockResinClump)) {
                continue;
            }
            Map<IBlockState, ModelResourceLocation> variants = event.getModelManager().getBlockModelShapes()
                    .getBlockStateMapper().getVariants(block);
            for (ModelResourceLocation key : new java.util.HashSet<ModelResourceLocation>(variants.values())) {
                IBakedModel model = event.getModelRegistry().getObject(key);
                if (model == null || model instanceof OnBark) {
                    continue;
                }
                IBakedModel on = wrapped.get(model);
                if (on == null) {
                    on = new OnBark(model);
                    wrapped.put(model, on);
                }
                event.getModelRegistry().putObject(key, on);
                keys++;
            }
        }
        RetroFutureTrickyTrials.LOGGER.debug("Resin clumps drawn on set-in bark: {} model locations, {} models", keys, wrapped.size());
    }

    /** The clump's model with each face moved onto its bark. */
    static final class OnBark implements IBakedModel {
        private final IBakedModel model;

        OnBark(IBakedModel model) {
            this.model = model;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
            Integer insets = state instanceof IExtendedBlockState ? ((IExtendedBlockState) state).getValue(BlockResinClump.INSETS) : null;
            IBlockState clean = state instanceof IExtendedBlockState ? ((IExtendedBlockState) state).getClean() : state;
            if (insets == null || insets == 0) {
                return this.model.getQuads(clean, side, rand);
            }
            // A moved face is no longer at its block's edge: it is drawn whatever is beside it (side null), never culled.
            List<BakedQuad> out = new ArrayList<BakedQuad>();
            for (BakedQuad q : this.model.getQuads(clean, side, rand)) {
                EnumFacing face = faceOf(q);
                int inset = face == null ? 0 : (insets >> (4 * face.getIndex())) & 15;
                if (inset == 0) {
                    out.add(q);
                } else if (side == null) {
                    out.add(moved(q, face, inset));
                }
            }
            if (side == null) {
                for (EnumFacing s : EnumFacing.values()) {
                    for (BakedQuad q : this.model.getQuads(clean, s, rand)) {
                        EnumFacing face = faceOf(q);
                        int inset = face == null ? 0 : (insets >> (4 * face.getIndex())) & 15;
                        if (inset != 0) {
                            out.add(moved(q, face, inset));
                        }
                    }
                }
            }
            return out;
        }

        /** The face of the block a quad lies on (its plane within half a pixel of that edge), or null. */
        @Nullable
        private static EnumFacing faceOf(BakedQuad q) {
            VertexFormat format = q.getFormat();
            int stride = format.getIntegerSize();
            int[] data = q.getVertexData();
            float[][] v = new float[4][3];
            for (int i = 0; i < 4; i++) {
                for (int a = 0; a < 3; a++) {
                    v[i][a] = Float.intBitsToFloat(data[i * stride + a]);
                }
            }
            for (EnumFacing f : EnumFacing.values()) {
                int axis = f.getAxis().ordinal();
                float edge = f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? 1.0F : 0.0F;
                boolean on = true;
                for (int i = 0; i < 4 && on; i++) {
                    on = Math.abs(v[i][axis] - edge) < 0.03F;
                }
                if (on) {
                    return f;
                }
            }
            return null;
        }

        private static BakedQuad moved(BakedQuad q, EnumFacing face, int inset) {
            int stride = q.getFormat().getIntegerSize();
            int[] data = q.getVertexData().clone();
            float d = inset / 16.0F;
            float[] by = {face.getXOffset() * d, face.getYOffset() * d, face.getZOffset() * d};
            for (int i = 0; i < 4; i++) {
                for (int a = 0; a < 3; a++) {
                    int at = i * stride + a;
                    data[at] = Float.floatToRawIntBits(Float.intBitsToFloat(data[at]) + by[a]);
                }
            }
            return new BakedQuad(data, q.getTintIndex(), null, q.getSprite(), q.shouldApplyDiffuseLighting(), q.getFormat());
        }

        @Override
        public boolean isAmbientOcclusion() {
            return this.model.isAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return this.model.isGui3d();
        }

        @Override
        public boolean isBuiltInRenderer() {
            return this.model.isBuiltInRenderer();
        }

        @Override
        public TextureAtlasSprite getParticleTexture() {
            return this.model.getParticleTexture();
        }

        @SuppressWarnings("deprecation")
        @Override
        public ItemCameraTransforms getItemCameraTransforms() {
            return this.model.getItemCameraTransforms();
        }

        @Override
        public ItemOverrideList getOverrides() {
            return this.model.getOverrides();
        }
    }
}
