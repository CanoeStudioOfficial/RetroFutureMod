package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelZombieVillager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Zombie villagers in 1.14's clothes: the zombie's body, its biome's outfit, its profession's and its rank.
 *
 * <p>1.12.2's renderer asks the profession for the one texture it draws ({@code VillagerProfession.getZombieSkin}). That
 * answer is changed for the length of one draw, so whatever renderer is in place, with its layers, draws the 1.14 skin,
 * and nothing is drawn twice. The skin is put together as the villagers' is ({@link VillagerSkinComposer}).
 *
 * <p>1.12.2's model takes its arms from another place of the texture and has no 1.14 hat, so the body's texture has the
 * arms moved there and no hat, and {@link VillagerHat} draws the hat from the plain one.
 */
@SideOnly(Side.CLIENT)
public final class ZombieVillagerSkins {

    private static final String ROOT = "textures/entity/zombie_villager/";
    private static final ResourceLocation BASE = own("zombie_villager");

    private static final List<RenderLivingBase<?>> LAYERED = new ArrayList<RenderLivingBase<?>>();

    private static Field skinField;
    private static boolean broken;

    /** What is changed for the zombie villager being drawn now. */
    @Nullable
    private static VillagerRegistry.VillagerProfession changed;
    @Nullable
    private static ResourceLocation before;
    /** The skin with its hat, for the layer; null while a zombie villager is drawn as in 1.12.2. */
    @Nullable
    private static ResourceLocation drawing;

    private static ResourceLocation own(String path) {
        return new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, ROOT + path + ".png");
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderPre(RenderLivingEvent.Pre<?> event) {
        if (!(event.getEntity() instanceof EntityZombieVillager)) {
            return;
        }
        restore();
        EntityZombieVillager zombie = (EntityZombieVillager) event.getEntity();
        // A renderer with a model of its own (Game Drops' babies, a model mod's) has textures of its own.
        if (broken || !ModConfig.display.useModernVillagerSkins
                || !(event.getRenderer().getMainModel() instanceof ModelZombieVillager)) {
            return;
        }
        try {
            VillagerRegistry.VillagerProfession profession = zombie.getForgeProfession();
            Look look = profession == null ? null : look(zombie, profession);
            if (look == null) {
                return;
            }
            addHat(event.getRenderer());
            if (skinField == null) {
                skinField = ReflectionHelper.findField(VillagerRegistry.VillagerProfession.class, "zombie");
            }
            before = (ResourceLocation) skinField.get(profession);
            skinField.set(profession, look.body);
            changed = profession;
            drawing = look.whole;
        } catch (Exception e) {
            broken = true;
            RetroFutureVillageAndPillage.LOGGER.error("Zombie villagers keep 1.12.2's textures: 1.14's could not be put on.", e);
        }
    }

    @SubscribeEvent
    public void onRenderPost(RenderLivingEvent.Post<?> event) {
        if (event.getEntity() instanceof EntityZombieVillager) {
            restore();
        }
    }

    private static void restore() {
        drawing = null;
        if (changed == null) {
            return;
        }
        try {
            skinField.set(changed, before);
        } catch (IllegalAccessException ignored) {
            // It was written a moment ago.
        }
        changed = null;
        before = null;
    }

    private static final class Look {
        final ResourceLocation body;
        final ResourceLocation whole;

        Look(ResourceLocation body, ResourceLocation whole) {
            this.body = body;
            this.whole = whole;
        }
    }

    /** @return the skin, or null for another mod's profession, which has a zombie of its own */
    @Nullable
    private static Look look(EntityZombieVillager zombie, VillagerRegistry.VillagerProfession profession) {
        int career = VillagerLevelCache.career(zombie);
        if (!VillagerSkin.dressesAsVanilla(profession, career)) {
            return null;
        }
        String typeName = VillagerLevelCache.type(zombie);
        if (typeName == null) {
            typeName = com.canoestudio.retrofuturevillageandpillage.data.VillagerTypes.forBiome(zombie.world.getBiome(new BlockPos(zombie)));
        }
        ResourceLocation type = own("type/" + typeName);
        // A baby wears its biome's clothes only, as in 1.14; and a server without this version says no career.
        ResourceLocation outfit = zombie.isChild() ? null : career < 0 ? VillagerSkin.defaultFor(profession)
                : VillagerSkin.professionFor(profession, career);
        String job = VillagerSkin.name(outfit);
        outfit = outfit == null ? null : own("profession/" + job);
        ResourceLocation badge = outfit != null && ModConfig.display.showLevelBadge && !"nitwit".equals(job)
                ? VillagerSkin.badgeFor(VillagerLevelCache.get(zombie)) : null;
        boolean typeHat = VillagerSkinComposer.typeHatShows(type, outfit);
        String key = "zombie_" + typeName + "_" + job + "_" + VillagerSkin.name(badge) + (typeHat ? "" : "_hatless");
        ResourceLocation hatless = typeHat ? null : type;
        ResourceLocation whole = VillagerSkinComposer.compose(key, hatless, BASE, type, outfit, badge);
        ResourceLocation body = VillagerSkinComposer.composeZombieBody(key + "_body", hatless, BASE, type, outfit, badge);
        return whole == null || body == null ? null : new Look(body, whole);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addHat(RenderLivingBase<?> renderer) throws IllegalAccessException {
        if (LAYERED.contains(renderer)) {
            return;
        }
        LAYERED.add(renderer);
        Field field = ReflectionHelper.findField(RenderLivingBase.class, "layerRenderers", "field_177097_h");
        ((List<LayerRenderer<?>>) field.get(renderer)).add(new Hat(renderer));
        RetroFutureVillageAndPillage.LOGGER.info("Zombie villager skins on {}.", renderer.getClass().getName());
    }

    private static final class Hat implements LayerRenderer<EntityZombieVillager> {
        private final RenderLivingBase<?> renderer;

        Hat(RenderLivingBase<?> renderer) {
            this.renderer = renderer;
        }

        @Override
        public void doRenderLayer(EntityZombieVillager zombie, float limbSwing, float limbSwingAmount, float partialTicks,
                                  float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            ModelBase model = this.renderer.getMainModel();
            if (drawing == null || zombie.isInvisible() || !(model instanceof ModelZombieVillager)) {
                return;
            }
            this.renderer.bindTexture(drawing);
            VillagerHat.renderZombie((ModelZombieVillager) model, zombie, scale);
        }

        @Override
        public boolean shouldCombineTextures() {
            return true;
        }
    }
}
