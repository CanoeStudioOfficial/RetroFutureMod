package com.canoestudio.retrofutureupdateaquatic.trident.client;

import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemTransformVec3f;
import net.minecraftforge.common.model.TRSRTransformation;
import net.minecraftforge.fml.common.Loader;
import org.apache.commons.lang3.tuple.Pair;

import javax.vecmath.Matrix4f;
import org.lwjgl.util.vector.Vector3f;

final class TridentHmi {

    static final boolean LOADED = Loader.isModLoaded("itemmyholdreforged");
    static boolean ownRender;

    /**
     * Right hand. Tuned in first person with the mod installed: the rotation is 1.14.4's turned 30 degrees about the
     * shaft so the prongs face the camera, and the translation puts the point 13 pixels above the butt in the fist.
     */
    private static final ItemTransformVec3f RIGHT = transform(-25.0F, -60.0F, 0.0F, -1.8F, 23.24F, 0.09F, 1.0F);
    /**
     * Left hand. Forge mirrors a left-hand matrix in x on both sides, so the rotation stays the same; the translation
     * moves by the rotated 16-pixel width of the item box, which puts the mirrored shaft in the left fist.
     */
    private static final ItemTransformVec3f LEFT = transform(-25.0F, -60.0F, 0.0F, -9.8F, 17.38F, -12.47F, 1.0F);

    private TridentHmi() {
    }

    private static ItemTransformVec3f transform(float rx, float ry, float rz, float tx, float ty, float tz, float scale) {
        return new ItemTransformVec3f(new Vector3f(rx, ry, rz), new Vector3f(tx / 16.0F, ty / 16.0F, tz / 16.0F), new Vector3f(scale, scale, scale));
    }

    static Pair<? extends IBakedModel, Matrix4f> handlePerspective(IBakedModel held, ItemCameraTransforms.TransformType type) {
        if (!LOADED || ownRender) {
            return null;
        }
        if (type == ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND) {
            return Pair.of(held, TRSRTransformation.from(RIGHT).getMatrix());
        }
        if (type == ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND) {
            return Pair.of(held, TRSRTransformation.from(LEFT).getMatrix());
        }
        return null;
    }
}
