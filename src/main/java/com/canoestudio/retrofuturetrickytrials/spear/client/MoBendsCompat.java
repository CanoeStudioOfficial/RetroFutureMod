package com.canoestudio.retrofuturetrickytrials.spear.client;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.fml.common.Loader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * The spear's third-person arm under Mo' Bends (1.2.x). Read by reflection, so Mo' Bends is never needed to build or
 * run.
 *
 * <p>Mo' Bends swaps a biped's {@code ModelRenderer}s for its own parts ({@code IModelPart}), which draw from a
 * quaternion ({@code getRotation()}) and ignore {@code rotateAngleX/Y/Z}; it sets them from the entity's animation
 * data ({@code BipedEntityData}) at {@code RenderLivingEvent.Pre}, before the model draws. Its arms hang from the body
 * and bend at a forearm. So the pose {@link SpearModelHooks#post} writes into the angles is lost, and a charge plays
 * Mo' Bends' eating animation instead (it treats any held item with no bow or block action as food).
 *
 * <p>{@link #pose} turns the angles {@code post} left on a spear arm into that arm's quaternion: vanilla's
 * {@code Z * Y * X}, taken out of the body's own turn so the arm points where it does without Mo' Bends, with the
 * forearm straight and Mo' Bends' own item tilt cleared. It writes the model's parts, for this frame, and the
 * entity's data, which Mo' Bends' armor layer reads and its next frame eases on from.
 */
final class MoBendsCompat {

    private static final String MOD_ID = "mobends";

    private static boolean looked;
    private static boolean loaded;
    private static Class<?> modelPart;
    private static Method getRotation;
    private static Field extension;
    private static Field database;
    private static Method dataOf;
    private static Class<?> bipedData;
    private static Field rightArm;
    private static Field leftArm;
    private static Field rightForeArm;
    private static Field leftForeArm;
    private static Field rightItem;
    private static Field leftItem;
    private static Method getSmooth;
    private static Method set;
    private static Method identity;
    private static Field qx;
    private static Field qy;
    private static Field qz;
    private static Field qw;
    private static boolean warned;

    private MoBendsCompat() {
    }

    /**
     * After {@link SpearModelHooks#post} has posed the spear arms in the angles: the same pose on Mo' Bends' parts.
     * Does nothing without Mo' Bends, or for a model it has not taken over.
     */
    static void pose(ModelBiped model, EntityLivingBase living, boolean right, boolean left) {
        lookUp();
        if (!loaded || !modelPart.isInstance(model.bipedRightArm) || !modelPart.isInstance(model.bipedBody)) {
            return;
        }
        try {
            float[] body = quaternion(getRotation.invoke(model.bipedBody));
            Object db = database.get(null);
            Object data = db == null ? null : dataOf.invoke(db, living);
            if (!bipedData.isInstance(data)) {
                data = null;
            }
            if (right) {
                arm(model.bipedRightArm, body, data, rightArm, rightForeArm, rightItem);
            }
            if (left) {
                arm(model.bipedLeftArm, body, data, leftArm, leftForeArm, leftItem);
            }
        } catch (Exception e) {
            warn(e);
        }
    }

    private static void arm(ModelRenderer arm, float[] body, Object data, Field armData, Field foreArmData, Field itemData)
            throws Exception {
        if (!modelPart.isInstance(arm)) {
            return;
        }
        float[] q = mul(conjugate(body), euler(arm.rotateAngleX, arm.rotateAngleY, arm.rotateAngleZ));
        set.invoke(getRotation.invoke(arm), q[0], q[1], q[2], q[3]);
        if (extension != null && extension.getDeclaringClass().isInstance(arm)) {
            Object foreArm = extension.get(arm);
            if (foreArm != null) {
                identity.invoke(getRotation.invoke(foreArm));
            }
        }
        if (data != null) {
            set.invoke(getRotation.invoke(armData.get(data)), q[0], q[1], q[2], q[3]);
            identity.invoke(getRotation.invoke(foreArmData.get(data)));
            identity.invoke(itemData.get(data));
        }
    }

    /** {@code SmoothOrientation} to {x, y, z, w}, from the quaternion it draws with. */
    private static float[] quaternion(Object orientation) throws Exception {
        Object q = getSmooth.invoke(orientation);
        return new float[] {qx.getFloat(q), qy.getFloat(q), qz.getFloat(q), qw.getFloat(q)};
    }

    /** {@code ModelRenderer}'s turn, {@code rotate(Z) rotate(Y) rotate(X)}, as one quaternion. */
    static float[] euler(float x, float y, float z) {
        float[] rx = {(float) Math.sin(x / 2.0F), 0.0F, 0.0F, (float) Math.cos(x / 2.0F)};
        float[] ry = {0.0F, (float) Math.sin(y / 2.0F), 0.0F, (float) Math.cos(y / 2.0F)};
        float[] rz = {0.0F, 0.0F, (float) Math.sin(z / 2.0F), (float) Math.cos(z / 2.0F)};
        return mul(mul(rz, ry), rx);
    }

    /** Hamilton product {@code a * b}: turning by {@code a}, then by {@code b} in {@code a}'s frame. */
    static float[] mul(float[] a, float[] b) {
        return new float[] {
                a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
                a[3] * b[1] + a[1] * b[3] + a[2] * b[0] - a[0] * b[2],
                a[3] * b[2] + a[2] * b[3] + a[0] * b[1] - a[1] * b[0],
                a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2]
        };
    }

    static float[] conjugate(float[] q) {
        return new float[] {-q[0], -q[1], -q[2], q[3]};
    }

    private static void lookUp() {
        if (looked) {
            return;
        }
        looked = true;
        if (!ModIds.loaded(MOD_ID)) {
            return;
        }
        try {
            modelPart = Class.forName("goblinbob.mobends.core.client.model.IModelPart");
            getRotation = modelPart.getMethod("getRotation");
            Class<?> orientation = Class.forName("goblinbob.mobends.core.math.SmoothOrientation");
            getSmooth = orientation.getMethod("getSmooth");
            set = orientation.getMethod("set", float.class, float.class, float.class, float.class);
            identity = orientation.getMethod("identity");
            Class<?> quat = Class.forName("goblinbob.mobends.core.math.Quaternion");
            qx = quat.getField("x");
            qy = quat.getField("y");
            qz = quat.getField("z");
            qw = quat.getField("w");
            bipedData = Class.forName("goblinbob.mobends.standard.data.BipedEntityData");
            rightArm = bipedData.getField("rightArm");
            leftArm = bipedData.getField("leftArm");
            rightForeArm = bipedData.getField("rightForeArm");
            leftForeArm = bipedData.getField("leftForeArm");
            rightItem = bipedData.getField("renderRightItemRotation");
            leftItem = bipedData.getField("renderLeftItemRotation");
            Class<?> db = Class.forName("goblinbob.mobends.core.data.EntityDatabase");
            database = db.getField("instance");
            dataOf = db.getMethod("get", EntityLivingBase.class);
            loaded = true;
        } catch (Exception e) {
            warn(e);
            return;
        }
        try {
            extension = Class.forName("goblinbob.mobends.core.client.model.ModelPartExtended").getDeclaredField("extension");
            extension.setAccessible(true);
        } catch (Exception e) {
            // Only straightens the forearm in this frame; the data still does it from the next.
            extension = null;
        }
    }

    private static void warn(Exception e) {
        if (!warned) {
            warned = true;
            RetroFutureTrickyTrials.LOGGER.warn("Mo' Bends is installed but its model could not be posed; the spear keeps Mo' Bends' own arm.", e);
        }
    }
}
