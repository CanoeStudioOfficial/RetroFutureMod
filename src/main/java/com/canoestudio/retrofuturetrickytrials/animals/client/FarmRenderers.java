package com.canoestudio.retrofuturetrickytrials.animals.client;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.animals.EntityColoredEgg;
import com.canoestudio.retrofuturetrickytrials.animals.FarmAnimals;
import com.canoestudio.retrofuturetrickytrials.animals.FarmVariant;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelChicken;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderChicken;
import net.minecraft.client.renderer.entity.RenderCow;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPig;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * 1.21.5's {@code CowRenderer}, {@code PigRenderer} and {@code ChickenRenderer}: each picks its model and texture by
 * the animal's variant. They extend 1.12.2's renderers, so the pig keeps its saddle layer and the chicken its wing
 * flapping.
 *
 * <p>With a model replacer such as Better Animal Models, whose models and textures share nothing with 1.21.5's, the
 * temperate animal is drawn by that mod's renderer ({@code temperate}) and the warm and cold ones by these.
 */
final class FarmRenderers {

    private FarmRenderers() {
    }

    static ResourceLocation texture(String mob, FarmVariant v) {
        return new ResourceLocation(RetroFutureTrickyTrials.MOD_ID, "textures/entity/" + mob + "/" + v.name + "_" + mob + ".png");
    }

    /**
     * A data pack's variant (RetroFutureCore 1.9.0): a new one draws its own texture (from a resource pack); one of ours
     * a pack changed keeps this mod's texture unless the pack names one outside {@code minecraft}, which 1.12.2 has
     * no farm variant textures in.
     */
    static ResourceLocation packTexture(net.minecraft.entity.Entity e, ResourceLocation own) {
        FarmAnimals.Kind kind = FarmAnimals.kindOf(e);
        if (kind == null) {
            return own;
        }
        com.canoestudio.retrofuturecore.datapack.registry.MobVariants.Kind core = FarmAnimals.coreKind(kind);
        if (!com.canoestudio.retrofuturecore.datapack.registry.MobVariants.packChanged(core)) {
            return own;
        }
        com.canoestudio.retrofuturecore.datapack.registry.MobVariants.Variant v =
                com.canoestudio.retrofuturecore.datapack.registry.MobVariants.get(core, FarmAnimals.variantId(e));
        ResourceLocation t = v == null ? null : v.texture("adult");
        if (t == null || v.owner != null && "minecraft".equals(t.getNamespace())) {
            return own;
        }
        return t;
    }

    private static ResourceLocation[] textures(String mob) {
        ResourceLocation[] out = new ResourceLocation[FarmVariant.values().length];
        for (FarmVariant v : FarmVariant.values()) {
            out[v.ordinal()] = texture(mob, v);
        }
        return out;
    }

    static final class Cow extends RenderCow {
        private final ModelBase[] models = new ModelBase[FarmVariant.values().length];
        private final ResourceLocation[] textures = textures("cow");

        /** Another mod's renderer for the temperate cow ({@link AnimalsClient#adoptReplacements}), or null. */
        Render<EntityCow> temperate;

        Cow(RenderManager manager) {
            super(manager);
            for (FarmVariant v : FarmVariant.values()) {
                this.models[v.ordinal()] = new ModelFarmCow(v);
            }
            this.mainModel = this.models[0];
        }

        @Override
        public void doRender(EntityCow entity, double x, double y, double z, float yaw, float partialTicks) {
            FarmVariant v = FarmAnimals.variant(entity);
            if (this.temperate != null && v == FarmVariant.TEMPERATE && !FarmAnimals.packVariant(entity)) {
                this.temperate.doRender(entity, x, y, z, yaw, partialTicks);
                return;
            }
            this.mainModel = this.models[v.ordinal()];
            super.doRender(entity, x, y, z, yaw, partialTicks);
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityCow entity) {
            return packTexture(entity, this.textures[FarmAnimals.variant(entity).ordinal()]);
        }
    }

    static final class Pig extends RenderPig {
        private final ModelBase[] models = new ModelBase[FarmVariant.values().length];
        private final ResourceLocation[] textures = textures("pig");

        /** Another mod's renderer for the temperate pig ({@link AnimalsClient#adoptReplacements}), or null. */
        Render<EntityPig> temperate;

        Pig(RenderManager manager) {
            super(manager);
            ModelBase plain = new ModelFarmPig(FarmVariant.TEMPERATE);
            this.models[FarmVariant.TEMPERATE.ordinal()] = plain;
            this.models[FarmVariant.WARM.ordinal()] = plain;
            this.models[FarmVariant.COLD.ordinal()] = new ModelFarmPig(FarmVariant.COLD);
            this.mainModel = plain;
        }

        @Override
        public void doRender(EntityPig entity, double x, double y, double z, float yaw, float partialTicks) {
            FarmVariant v = FarmAnimals.variant(entity);
            if (this.temperate != null && v == FarmVariant.TEMPERATE && !FarmAnimals.packVariant(entity)) {
                this.temperate.doRender(entity, x, y, z, yaw, partialTicks);
                return;
            }
            this.mainModel = this.models[v.ordinal()];
            super.doRender(entity, x, y, z, yaw, partialTicks);
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityPig entity) {
            return packTexture(entity, this.textures[FarmAnimals.variant(entity).ordinal()]);
        }
    }

    static final class Chicken extends RenderChicken {
        private final ModelBase[] models = new ModelBase[FarmVariant.values().length];
        private final ResourceLocation[] textures = textures("chicken");

        /** Another mod's renderer for the temperate chicken ({@link AnimalsClient#adoptReplacements}), or null. */
        Render<EntityChicken> temperate;

        Chicken(RenderManager manager) {
            super(manager);
            ModelBase plain = new ModelChicken();
            this.models[FarmVariant.TEMPERATE.ordinal()] = plain;
            this.models[FarmVariant.WARM.ordinal()] = plain;
            this.models[FarmVariant.COLD.ordinal()] = new ModelColdChicken();
            this.mainModel = plain;
        }

        @Override
        public void doRender(EntityChicken entity, double x, double y, double z, float yaw, float partialTicks) {
            FarmVariant v = FarmAnimals.variant(entity);
            if (this.temperate != null && v == FarmVariant.TEMPERATE && !FarmAnimals.packVariant(entity)) {
                this.temperate.doRender(entity, x, y, z, yaw, partialTicks);
                return;
            }
            this.mainModel = this.models[v.ordinal()];
            super.doRender(entity, x, y, z, yaw, partialTicks);
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityChicken entity) {
            return packTexture(entity, this.textures[FarmAnimals.variant(entity).ordinal()]);
        }
    }

    /** The thrown blue or brown egg, drawn as its item, as 1.12.2 draws its egg. */
    static final class Egg extends RenderSnowball<EntityColoredEgg> {
        Egg(RenderManager manager, RenderItem items) {
            super(manager, null, items);
        }

        @Override
        public ItemStack getStackToRender(EntityColoredEgg entity) {
            return entity.item() == null ? ItemStack.EMPTY : new ItemStack(entity.item());
        }
    }
}
