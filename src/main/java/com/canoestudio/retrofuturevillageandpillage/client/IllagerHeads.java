package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelIllager;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerCustomHead;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.monster.AbstractIllager;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * 1.14's {@code IllagerRenderer} draws whatever an illager wears on its head ({@code HeadLayer}), so a raid or patrol
 * captain shows the ominous banner. 1.12.2's vindicator, evoker and illusioner renderers have no such layer: the banner
 * was in the head slot, sent to the client, and never drawn. This adds 1.12.2's own {@link LayerCustomHead} (the same
 * transform as current Java's {@code CustomHeadLayer}) to each illager renderer in use, once, on its first draw, as
 * {@link LayerInstaller} does for villagers, so a renderer another mod put in place keeps its own layers. The
 * pillager's renderer is ours and has the layer from the start.
 */
@SideOnly(Side.CLIENT)
public final class IllagerHeads {

    private static final Field LAYERS = ReflectionHelper.findField(RenderLivingBase.class, "layerRenderers", "field_177097_h");
    private static final Set<Render<?>> SEEN = Collections.newSetFromMap(new IdentityHashMap<Render<?>, Boolean>());

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderLiving(RenderLivingEvent.Pre<?> event) {
        if (event.getEntity() instanceof AbstractIllager && SEEN.add(event.getRenderer())) {
            install(event.getRenderer());
        }
    }

    /**
     * Gives an illager renderer a head layer if it has none.
     *
     * @return true if the renderer draws head items now (it had a layer, or got one)
     */
    @SuppressWarnings("unchecked")
    public static boolean install(Render<?> render) {
        if (!(render instanceof RenderLivingBase)) {
            return false;
        }
        RenderLivingBase<?> living = (RenderLivingBase<?>) render;
        try {
            List<LayerRenderer<?>> layers = (List<LayerRenderer<?>>) LAYERS.get(living);
            for (LayerRenderer<?> layer : layers) {
                if (layer instanceof LayerCustomHead) {
                    return true;
                }
            }
            ModelRenderer head = head(living.getMainModel());
            if (head == null) {
                return false;
            }
            layers.add((LayerRenderer) new LayerCustomHead(head));
            return true;
        } catch (IllegalAccessException | RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not add a head layer to {}; illager captains there will not show their banner.",
                    render.getClass().getName(), e);
            return false;
        }
    }

    private static ModelRenderer head(ModelBase model) {
        if (model instanceof ModelIllager) {
            return ((ModelIllager) model).head;
        }
        if (model instanceof ModelPillager) {
            return ((ModelPillager) model).getHead();
        }
        return null;
    }
}
