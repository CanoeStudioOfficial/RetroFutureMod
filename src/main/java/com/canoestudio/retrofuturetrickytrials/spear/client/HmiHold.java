package com.canoestudio.retrofuturetrickytrials.spear.client;

import net.minecraft.client.renderer.block.model.ItemTransformVec3f;
import net.minecraftforge.common.model.TRSRTransformation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.util.vector.Vector3f;

import javax.vecmath.Matrix4f;

/**
 * The idle spear's first-person transform with Item My Hold - Reforged installed. That mod draws its own arm in a
 * tool pose and then draws the item with the model's first-person transform, which for the long in-hand model is
 * written for the plain vanilla hand. These put the long spear in that mod's fist instead: upright, head up and
 * leaning in a little, the grip near the butt, as modern Java holds it.
 */
@SideOnly(Side.CLIENT)
final class HmiHold {

    /**
     * Right hand. Tuned in first person with the mod installed: the in-hand sprite's diagonal turned upright and its
     * face turned toward the camera, the texel 8 in from the butt in the fist, the in-hand model's own scale.
     */
    private static final Matrix4f RIGHT = matrix(-25.0F, -30.0F, -45.0F);
    /**
     * Left hand. Forge mirrors a left-hand matrix in x on both sides, which also mirrors the flat sprite: the same
     * pose turned half round about y draws the mirror of the right hand.
     */
    private static final Matrix4f LEFT = matrix(155.0F, 30.0F, -135.0F);

    private HmiHold() {
    }

    private static Matrix4f matrix(float rx, float ry, float rz) {
        ItemTransformVec3f t = new ItemTransformVec3f(new Vector3f(rx, ry, rz),
                new Vector3f(1.13F / 16.0F, 2.17F / 16.0F, -2.14F / 16.0F), new Vector3f(1.36F, 1.36F, 0.68F));
        return TRSRTransformation.from(t).getMatrix();
    }

    /** A copy, since the caller's renderer may change the matrix it is given. */
    static Matrix4f matrix(boolean right) {
        return new Matrix4f(right ? RIGHT : LEFT);
    }
}
