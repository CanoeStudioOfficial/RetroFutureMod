package com.canoestudio.retrofuturegamedrops.babies.client.render;

import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;

import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Method;

/**
 * Stands in for vanilla's renderer of one mob: babies go to the 26.3 baby renderer while
 * Core's {@code VanillaRevisions.babyModels()} (read every frame: 26.1 installed, Core's textures switch on, and
 * {@code babies.enabled && babies.babyModels}, the switch this mod hands Core), everything else to vanilla's renderer
 * untouched. The other backports draw their own babies by the same answer. A mob whose adult 26.1 also redrew (the
 * rabbit) has an adult renderer too, which draws adults while its {@link BabyRender#handles} says so.
 */
public final class BabyWrapper<T extends EntityLiving> extends Render<T> {

    private static Method getEntityTexture;

    private final Render<T> vanilla;
    private final BabyRender<T> baby;
    private final BabyRender<T> adult;

    public BabyWrapper(Render<T> vanilla, BabyRender<T> baby) {
        this(vanilla, baby, null);
    }

    /** @param adult 26.1's adult renderer, or null to leave adults to vanilla's */
    public BabyWrapper(Render<T> vanilla, BabyRender<T> baby, BabyRender<T> adult) {
        super(vanilla.getRenderManager());
        this.vanilla = vanilla;
        this.baby = baby;
        this.adult = adult;
    }

    public Render<T> vanilla() {
        return vanilla;
    }

    private boolean useBaby(T entity) {
        return entity.isChild() && VanillaRevisions.babyModels() && baby.handles(entity);
    }

    private boolean useAdult(T entity) {
        return adult != null && !entity.isChild() && adult.handles(entity);
    }

    private Render<T> pick(T entity) {
        return useBaby(entity) ? baby : useAdult(entity) ? adult : vanilla;
    }

    @Override
    public void doRender(T entity, double x, double y, double z, float entityYaw, float partialTicks) {
        pick(entity).doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void doRenderShadowAndFire(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        pick((T) entity).doRenderShadowAndFire(entity, x, y, z, yaw, partialTicks);
    }

    @Override
    public boolean shouldRender(T entity, ICamera camera, double camX, double camY, double camZ) {
        return vanilla.shouldRender(entity, camera, camX, camY, camZ);
    }

    @Override
    public void setRenderOutlines(boolean renderOutlines) {
        super.setRenderOutlines(renderOutlines);
        vanilla.setRenderOutlines(renderOutlines);
        baby.setRenderOutlines(renderOutlines);
        if (adult != null) {
            adult.setRenderOutlines(renderOutlines);
        }
    }

    @Override
    public boolean isMultipass() {
        return vanilla.isMultipass();
    }

    @Override
    public void renderMultipass(T entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (!useBaby(entity) && !useAdult(entity)) {
            vanilla.renderMultipass(entity, x, y, z, entityYaw, partialTicks);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(T entity) {
        if (useBaby(entity)) {
            return baby.texture(entity);
        }
        if (useAdult(entity)) {
            return adult.texture(entity);
        }
        try {
            if (getEntityTexture == null) {
                getEntityTexture = ReflectionHelper.findMethod(Render.class, "getEntityTexture", "func_110775_a", Entity.class);
            }
            return (ResourceLocation) getEntityTexture.invoke(vanilla, entity);
        } catch (Exception e) {
            if (!textureFailed) {
                textureFailed = true;
                com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops.LOGGER.warn("Baby models: could not ask "
                        + vanilla.getClass().getName() + " for its texture; it gets none from the wrapper (logged once).", e);
            }
            return null;
        }
    }

    private boolean textureFailed;
}
