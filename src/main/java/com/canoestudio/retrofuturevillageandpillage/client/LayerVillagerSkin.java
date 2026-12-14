package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.trade.VillagerLevel;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class LayerVillagerSkin implements LayerRenderer<EntityVillager> {

    private final RenderLivingBase<?> renderer;

    public LayerVillagerSkin(RenderLivingBase<?> renderer) {
        this.renderer = renderer;
    }

    @Override
    public void doRenderLayer(EntityVillager villager, float limbSwing, float limbSwingAmount,
                              float partialTicks, float ageInTicks, float netHeadYaw,
                              float headPitch, float scale) {
        // Another mod's texture was blanked for this draw only; the renderer's own pass is done.
        VanillaSkinSuppressor.restore();
        if (!ModConfig.display.useModernVillagerSkins || villager.isInvisible()) {
            return;
        }

        boolean modern = VillagerSkin.dressesAsVanilla(villager);
        ResourceLocation skin = modern ? skinFor(villager) : modSkinFor(villager);
        modern = modern && skin != null;
        if (skin == null) {
            // The 1.14 skin could not be built - a texture missing from a resource pack, or the jar
            // replaced underneath a running game. The vanilla skin underneath has been blanked, so
            // drawing nothing here would leave only the villager's shadow. Its own 1.12.2 texture
            // is drawn instead.
            skin = VanillaSkinSuppressor.original(villager.getProfessionForge());
        }
        if (skin == null) {
            return;
        }

        ModelBase model = this.renderer.getMainModel();
        if (model == null) {
            return;
        }

        this.renderer.bindTexture(skin);
        // 1.14's head shake. The 1.12.2 model sets the head's pitch as it renders, so the shake's
        // bowed head is handed in as the pitch; it never touches the roll, which is set beforehand.
        net.minecraft.client.model.ModelRenderer head = model instanceof net.minecraft.client.model.ModelVillager
                ? ((net.minecraft.client.model.ModelVillager) model).villagerHead : null;
        if (head != null) {
            head.rotateAngleZ = HeadShake.roll(villager, ageInTicks);
            headPitch = HeadShake.pitch(villager, headPitch);
        }
        model.render(villager, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        // The 1.12.2 model has nowhere to put a hat, so the hat is a box of its own on the head.
        // Only on a 1.14 skin: the 1.12.2 fallback was never drawn for one.
        if (modern) {
            VillagerHat.render(model, scale);
        }
        if (head != null) {
            head.rotateAngleZ = 0.0F;
        }
    }

    @javax.annotation.Nullable
    private ResourceLocation modSkinFor(EntityVillager villager) {
        ResourceLocation own = VanillaSkinSuppressor.original(villager.getProfessionForge());
        if (own == null) {
            return null;
        }
        ResourceLocation badge = ModConfig.display.showLevelBadge && VillagerLevelCache.career(villager) > 0
                && !villager.isChild() ? VillagerSkin.badgeFor(VillagerLevelCache.get(villager)) : null;
        if (badge == null) {
            return own;
        }
        String key = "mod_" + own.getNamespace() + "_" + VillagerSkin.name(own) + "_" + VillagerSkin.name(badge);
        ResourceLocation composed = VillagerSkinComposer.compose(key, null, own, badge);
        return composed != null ? composed : own;
    }

    private ResourceLocation skinFor(EntityVillager villager) {
        // A villager that has not picked a career yet - which is every villager until its trade list
        // is first built - has no profession outfit. 1.14 dresses an unemployed villager in plain
        // biome clothing, and doing the same means it is never left with nothing to render.
        ResourceLocation profession = VillagerSkin.professionFor(villager);
        ResourceLocation type = VillagerSkin.typeFor(villager);

        // No badge without a job. The badge is a rank within a profession, so wearing one while
        // unemployed reads as a villager that has a trade when it has none - and 1.14 never shows
        // one on an unemployed villager either.
        //
        // Nor on a nitwit, which wears its own outfit but has no rank to show. 1.14.4 drew one on
        // nitwits anyway; later versions stopped, and a nitwit with a stone badge reads as a novice
        // in something rather than as the villager who does nothing.
        int level = VillagerLevelCache.get(villager);
        boolean employed = VillagerLevelCache.career(villager) > 0;

        ResourceLocation badge = ModConfig.display.showLevelBadge && employed && !villager.isChild()
                && !VillagerSkin.isNitwit(villager)
                ? VillagerSkin.badgeFor(level)
                : null;

        // A biome hat under a profession's is hidden, as 1.14 does - a snowy farmer wears the straw
        // hat rather than both at once.
        boolean typeHat = VillagerSkinComposer.typeHatShows(type, profession);

        String key = VillagerSkin.name(type) + "_" + VillagerSkin.name(profession)
                + "_" + (badge == null ? "none" : VillagerSkin.name(badge)) + (typeHat ? "" : "_hatless");

        return VillagerSkinComposer.compose(key, typeHat ? null : type,
                VillagerSkin.BASE, type, profession, badge);
    }

    @Override
    public boolean shouldCombineTextures() {
        return true;
    }
}
