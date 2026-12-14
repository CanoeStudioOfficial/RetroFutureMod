package com.canoestudio.retrofuturecore.attribute;

import com.google.common.collect.MapMaker;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.util.math.AxisAlignedBB;

import java.util.Map;

public final class AttributeHooks {

    private static final Map<Entity, State> STATES = new MapMaker().weakKeys().concurrencyLevel(2).<Entity, State>makeMap();

    private static volatile boolean anyScaled;

    private static final ThreadLocal<EyeFrame> EYES = new ThreadLocal<EyeFrame>() {
        @Override
        protected EyeFrame initialValue() {
            return new EyeFrame();
        }
    };

    static final class State {
        float baseWidth = -1.0F;
        float baseHeight = -1.0F;
        float applied = 1.0F;
        float stepAdded;
        float stepLeft = Float.NaN;
    }

    private static final class EyeFrame {
        int depth;
        Entity entity;
        float savedHeight;
        float scale;
    }

    private AttributeHooks() {
    }

    static State state(Entity entity) {
        State s = STATES.get(entity);
        if (s == null) {
            s = new State();
            STATES.put(entity, s);
        }
        return s;
    }

    static float appliedScale(Entity entity) {
        State s = STATES.get(entity);
        return s == null ? 1.0F : s.applied;
    }

    static boolean anyScaled() {
        return anyScaled;
    }

    // -- PA1: Entity.setSize -------------------------------------------------------------------------------------

    public static float sizeWidth(Entity entity, float width, float height) {
        if (!(entity instanceof EntityLivingBase)) {
            return width;
        }
        State s = state(entity);
        s.baseWidth = width;
        s.baseHeight = height;
        return s.applied == 1.0F ? width : width * s.applied;
    }

    public static float sizeHeight(Entity entity, float height) {
        if (!(entity instanceof EntityLivingBase)) {
            return height;
        }
        State s = STATES.get(entity);
        return s == null || s.applied == 1.0F ? height : height * s.applied;
    }

    static void refreshScale(EntityLivingBase entity) {
        IAttributeInstance i = entity.getAttributeMap().getAttributeInstance(CoreAttributes.SCALE);
        float target = i == null ? 1.0F : (float) i.getAttributeValue();
        State s = STATES.get(entity);
        if (s == null) {
            if (target == 1.0F) {
                return;
            }
            s = state(entity);
        }
        if (s.applied == target) {
            return;
        }
        if (s.baseWidth < 0.0F) {
            s.baseWidth = entity.width / s.applied;
            s.baseHeight = entity.height / s.applied;
        }
        s.applied = target;
        if (target != 1.0F) {
            anyScaled = true;
        }
        entity.width = s.baseWidth * target;
        entity.height = s.baseHeight * target;
        double half = entity.width / 2.0D;
        entity.setEntityBoundingBox(new AxisAlignedBB(entity.posX - half, entity.posY, entity.posZ - half,
                entity.posX + half, entity.posY + entity.height, entity.posZ + half));
    }

    // -- PA2: getEyeHeight ---------------------------------------------------------------------------------------

    public static void eyeEnter(Object self) {
        if (!anyScaled) {
            return;
        }
        EyeFrame f = EYES.get();
        if (f.depth++ == 0 && self instanceof EntityLivingBase) {
            State s = STATES.get(self);
            if (s != null && s.applied != 1.0F && s.baseHeight >= 0.0F) {
                Entity e = (Entity) self;
                f.entity = e;
                f.savedHeight = e.height;
                f.scale = s.applied;
                e.height = s.baseHeight;
            }
        }
    }

    public static float eyeExit(float eyes) {
        if (!anyScaled) {
            return eyes;
        }
        EyeFrame f = EYES.get();
        if (f.depth == 0) {
            return eyes;
        }
        if (--f.depth == 0 && f.entity != null) {
            f.entity.height = f.savedHeight;
            f.entity = null;
            return eyes * f.scale;
        }
        return eyes;
    }

    static void resetEyes() {
        EyeFrame f = EYES.get();
        if (f.entity != null) {
            f.entity.height = f.savedHeight;
            f.entity = null;
        }
        f.depth = 0;
    }

    // -- PA3/PA4/PA5: EntityLivingBase ---------------------------------------------------------------------------

    public static double gravity(double vanilla, EntityLivingBase entity) {
        IAttributeInstance i = entity.getAttributeMap().getAttributeInstance(CoreAttributes.GRAVITY);
        if (i == null) {
            return vanilla;
        }
        double g = i.getAttributeValue();
        return g == 0.08D ? vanilla : vanilla * g / 0.08D;
    }

    public static float waterEfficiency(float depthStrider, EntityLivingBase entity) {
        IAttributeInstance i = entity.getAttributeMap().getAttributeInstance(CoreAttributes.WATER_MOVEMENT_EFFICIENCY);
        double a = i == null ? 0.0D : i.getAttributeValue();
        return a == 0.0D ? depthStrider : depthStrider + (float) (a * 3.0D);
    }

    public static boolean ownsAir(EntityLivingBase entity) {
        IAttributeInstance i = entity.getAttributeMap().getAttributeInstance(CoreAttributes.OXYGEN_BONUS);
        return i != null && i.getAttributeValue() != 0.0D;
    }

    public static int decreaseAir(EntityLivingBase entity, int air) {
        double bonus = EnchantmentHelper.getRespirationModifier(entity)
                + CoreAttributes.value(entity, CoreAttributes.OXYGEN_BONUS);
        return bonus > 0.0D && entity.getRNG().nextDouble() >= 1.0D / (bonus + 1.0D) ? air : air - 1;
    }

    // -- PA6: EnchantmentProtection.getFireTimeForEntity ---------------------------------------------------------

    public static int burnTicks(EntityLivingBase entity, int ticks) {
        IAttributeInstance i = entity.getAttributeMap().getAttributeInstance(CoreAttributes.BURNING_TIME);
        double b = i == null ? 1.0D : i.getAttributeValue();
        return b == 1.0D ? ticks : (int) Math.floor(ticks * b);
    }

    // -- PA7: BlockSoulSand ---------------------------------------------------------------------------------------

    public static double soulSand(double vanilla, Entity entity) {
        if (!(entity instanceof EntityLivingBase)) {
            return vanilla;
        }
        double m = CoreAttributes.value((EntityLivingBase) entity, CoreAttributes.MOVEMENT_EFFICIENCY);
        return m == 0.0D ? vanilla : vanilla + (1.0D - vanilla) * m;
    }

    // -- PA8: NetHandlerPlayServer.processUseEntity -------------------------------------------------------------

    public static double entityReachSq(double vanilla, NetHandlerPlayServer handler) {
        EntityPlayerMP player = handler.player;
        if (player == null) {
            return vanilla;
        }
        double reach = CoreAttributes.value(player, CoreAttributes.ENTITY_INTERACTION_RANGE) + 3.0D;
        return reach == 6.0D ? vanilla : vanilla * reach * reach / 36.0D;
    }

    // -- events' helpers -----------------------------------------------------------------------------------------

    static double nativeBase(EntityLivingBase entity, IAttribute attribute) {
        if (entity instanceof AbstractHorse) {
            if (attribute == CoreAttributes.SAFE_FALL_DISTANCE) {
                return 6.0D;
            }
            if (attribute == CoreAttributes.FALL_DAMAGE_MULTIPLIER) {
                return 0.5D;
            }
            if (attribute == CoreAttributes.STEP_HEIGHT) {
                return 1.0D;
            }
        }
        return attribute.getDefaultValue();
    }

    static void step(EntityLivingBase entity) {
        IAttributeInstance i = entity.getAttributeMap().getAttributeInstance(CoreAttributes.STEP_HEIGHT);
        if (i == null) {
            return;
        }
        float add = (float) (i.getAttributeValue() - nativeBase(entity, CoreAttributes.STEP_HEIGHT));
        State s = STATES.get(entity);
        if (s == null) {
            if (add == 0.0F) {
                return;
            }
            s = state(entity);
        }
        float own = entity.stepHeight == s.stepLeft ? entity.stepHeight - s.stepAdded : entity.stepHeight;
        if (add == 0.0F && s.stepAdded == 0.0F) {
            return;
        }
        entity.stepHeight = Math.max(0.0F, own + add);
        s.stepAdded = entity.stepHeight - own;
        s.stepLeft = entity.stepHeight;
    }
}
