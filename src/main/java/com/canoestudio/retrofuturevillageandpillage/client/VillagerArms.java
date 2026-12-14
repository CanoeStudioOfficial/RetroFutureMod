package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelVillager;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.reflect.Field;

@SideOnly(Side.CLIENT)
final class VillagerArms {

    private VillagerArms() {
    }

    static void mirrorLeftArm(ModelBase model) {
        if (!(model instanceof ModelVillager)) {
            return;
        }
        ModelRenderer arms = ((ModelVillager) model).villagerArms;
        if (arms == null || arms.cubeList.size() != 3) {
            return;
        }
        ModelBox left = arms.cubeList.get(1);
        if (left.posX1 != 4.0F || left.posY1 != -2.0F || left.posZ1 != -2.0F) {
            return;
        }

        arms.cubeList.set(1, new ModelBox(arms, 44, 22, 4.0F, -2.0F, -2.0F, 4, 8, 4, 0.0F, true));

        // A model already drawn has its boxes baked into a display list, which would keep the old
        // arm. Clearing the flag makes it bake again on the next draw.
        try {
            Field compiled = ReflectionHelper.findField(ModelRenderer.class, "compiled", "field_78812_q");
            compiled.setAccessible(true);
            compiled.setBoolean(arms, false);
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.debug("Could not re-bake the villager's arms; the mirrored arm shows after a "
                    + "resource reload.", e);
        }
    }
}
