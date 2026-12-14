package com.canoestudio.retrofutureupdateaquatic.phantom;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.Owners;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class FamilyCats {

    private static final ResourceLocation CAT = new ResourceLocation(Owners.VILLAGE_AND_PILLAGE, "cat");
    private static final int OWNER_FEAR_INTERVAL = 10;
    private static final float OCELOT_VOLUME = 0.4F;

    private static boolean looked;
    @Nullable
    private static Class<? extends Entity> catClass;
    @Nullable
    private static Method hiss;
    @Nullable
    private static Field ownerCats;
    @Nullable
    private static Field ownerPhantomsFearCats;

    private FamilyCats() {
    }

    @Nullable
    static Class<? extends Entity> ownerCat() {
        if (!looked) {
            looked = true;
            if (Owners.present(Owners.VILLAGE_AND_PILLAGE)) {
                Class<? extends Entity> c = EntityList.getClass(CAT);
                if (c != null && EntityLiving.class.isAssignableFrom(c)) {
                    catClass = c;
                    try {
                        hiss = c.getMethod("hiss");
                    } catch (NoSuchMethodException e) {
                        hiss = null;
                    }
                }
                try {
                    Class<?> config = Class.forName("com.canoestudio.retrofuturevillageandpillage.ModConfig");
                    ownerCats = config.getField("cats");
                    ownerPhantomsFearCats = ownerCats.getType().getField("phantomsFearCats");
                } catch (ReflectiveOperationException | RuntimeException e) {
                    ownerCats = null;
                    ownerPhantomsFearCats = null;
                }
            }
        }
        return catClass;
    }

    static List<EntityLiving> catsIn(EntityLivingBase around, AxisAlignedBB box) {
        List<EntityLiving> cats = new ArrayList<EntityLiving>();
        Class<? extends Entity> owner = ownerCat();
        if (owner != null) {
            for (Entity cat : around.world.getEntitiesWithinAABB(owner, box)) {
                if (cat.isEntityAlive()) {
                    cats.add((EntityLiving) cat);
                }
            }
        }
        for (EntityOcelot ocelot : around.world.getEntitiesWithinAABB(EntityOcelot.class, box)) {
            if (ocelot.isEntityAlive() && ocelot.isTamed()) {
                cats.add(ocelot);
            }
        }
        return cats;
    }

    static void hiss(EntityLiving cat) {
        if (hiss != null && catClass != null && catClass.isInstance(cat)) {
            try {
                hiss.invoke(cat);
                return;
            } catch (ReflectiveOperationException | RuntimeException e) {
                hiss = null;
            }
        }
        Random r = cat.getRNG();
        float pitch = (r.nextFloat() - r.nextFloat()) * 0.2F + (cat.isChild() ? 1.5F : 1.0F);
        cat.playSound(SoundEvents.ENTITY_CAT_HISS, OCELOT_VOLUME, pitch);
    }

    private static boolean ownerFearOn() {
        if (ownerCats == null || ownerPhantomsFearCats == null) {
            return true;
        }
        try {
            return ownerPhantomsFearCats.getBoolean(ownerCats.get(null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return true;
        }
    }

    static boolean ownerFearWouldAct(EntityPhantom phantom) {
        Class<? extends Entity> owner = ownerCat();
        return owner != null
                && phantom.ticksExisted % OWNER_FEAR_INTERVAL == 0
                && phantom.realAttackTarget() != null
                && ownerFearOn()
                && !phantom.world.getEntitiesWithinAABB(owner, phantom.getEntityBoundingBox().grow(EntityPhantom.CAT_RANGE)).isEmpty();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void beforeUpdateHandlers(LivingEvent.LivingUpdateEvent event) {
        if (event.getEntityLiving() instanceof EntityPhantom && !event.getEntityLiving().world.isRemote) {
            EntityPhantom phantom = (EntityPhantom) event.getEntityLiving();
            phantom.hideTargetFromOthers(ownerFearWouldAct(phantom));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void afterUpdateHandlers(LivingEvent.LivingUpdateEvent event) {
        if (event.getEntityLiving() instanceof EntityPhantom) {
            ((EntityPhantom) event.getEntityLiving()).hideTargetFromOthers(false);
        }
    }
}
