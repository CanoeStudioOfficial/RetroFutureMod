package com.canoestudio.retrofuturetrickytrials.locator;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSkull;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;

import java.awt.Color;
import java.util.UUID;

public final class Waypoints {

    public static final double MAX_RANGE = 6.0E7D;
    public static final float REALLY_FAR_DISTANCE = 332.0F;
    public static final float AZIMUTH_STEP = 0.008726646F;

    public static final IAttribute TRANSMIT_RANGE = new RangedAttribute(null, "waypoint_transmit_range", 0.0D, 0.0D, MAX_RANGE)
            .setDescription("Waypoint Transmit Range");
    public static final IAttribute RECEIVE_RANGE = new RangedAttribute(null, "waypoint_receive_range", 0.0D, 0.0D, MAX_RANGE)
            .setDescription("Waypoint Receive Range");

    public static final UUID HIDE_ID = UUID.fromString("b9f5f3a6-6a0e-4c8b-9a71-2f0f3c1d6e01");
    public static final UUID CROUCH_ID = UUID.fromString("b9f5f3a6-6a0e-4c8b-9a71-2f0f3c1d6e02");
    public static final UUID INVISIBILITY_ID = UUID.fromString("b9f5f3a6-6a0e-4c8b-9a71-2f0f3c1d6e03");

    static final AttributeModifier HIDE = new AttributeModifier(HIDE_ID, "waypoint_transmit_range_hide", -1.0D, 2).setSaved(false);
    static final AttributeModifier CROUCH = new AttributeModifier(CROUCH_ID, "waypoint_transmit_range_crouch", -1.0D, 2).setSaved(false);

    public static final byte EMPTY = 0;
    public static final byte BLOCK = 1;
    public static final byte CHUNK = 2;
    public static final byte AZIMUTH = 3;

    private Waypoints() {
    }

    public static void addAttributes(EntityPlayer player) {
        if (player.getAttributeMap().getAttributeInstanceByName(TRANSMIT_RANGE.getName()) == null) {
            player.getAttributeMap().registerAttribute(TRANSMIT_RANGE).setBaseValue(MAX_RANGE);
        }
        if (player.getAttributeMap().getAttributeInstanceByName(RECEIVE_RANGE.getName()) == null) {
            player.getAttributeMap().registerAttribute(RECEIVE_RANGE).setBaseValue(MAX_RANGE);
        }
    }

    public static double value(EntityLivingBase entity, IAttribute attribute) {
        IAttributeInstance instance = entity.getAttributeMap().getAttributeInstanceByName(attribute.getName());
        return instance == null ? 0.0D : instance.getAttributeValue();
    }

    public static boolean transmits(EntityLivingBase entity) {
        return value(entity, TRANSMIT_RANGE) > 0.0D;
    }

    public static boolean receives(EntityPlayer player) {
        return value(player, RECEIVE_RANGE) > 0.0D;
    }

    public static boolean hidesWearer(ItemStack head) {
        if (head.isEmpty()) {
            return false;
        }
        Item item = head.getItem();
        if (item instanceof ItemSkull || item == Item.getItemFromBlock(Blocks.PUMPKIN)) {
            return true;
        }
        Block block = Block.getBlockFromItem(item);
        if (block == Blocks.PUMPKIN || block == Blocks.SKULL) {
            return true;
        }
        ResourceLocation name = item.getRegistryName();
        return name != null && ("carved_pumpkin".equals(name.getPath()) || "piglin_head".equals(name.getPath()));
    }

    public static boolean crouching(EntityPlayer player) {
        return player.isSneaking() && !player.capabilities.isFlying && !player.isElytraFlying() && !player.isPlayerSleeping();
    }

    public static void updateModifiers(EntityPlayer player) {
        IAttributeInstance range = player.getAttributeMap().getAttributeInstanceByName(TRANSMIT_RANGE.getName());
        if (range == null) {
            return;
        }
        set(range, CROUCH, crouching(player));
        set(range, HIDE, hidesWearer(player.getItemStackFromSlot(EntityEquipmentSlot.HEAD)));
        // The effect applies its own modifier; this keeps it right where the effect was loaded from a save before the
        // attribute existed on the player (1.12.2 restores saved modifiers only for attributes already registered).
        PotionEffect invisibility = player.getActivePotionEffect(MobEffects.INVISIBILITY);
        boolean has = range.getModifier(INVISIBILITY_ID) != null;
        if (invisibility != null && !has) {
            range.applyModifier(new AttributeModifier(INVISIBILITY_ID, "effect.waypoint_transmit_range_hide",
                    -1.0D * (invisibility.getAmplifier() + 1), 2).setSaved(false));
        } else if (invisibility == null && has) {
            range.removeModifier(INVISIBILITY_ID);
        }
    }

    private static void set(IAttributeInstance range, AttributeModifier modifier, boolean on) {
        boolean has = range.getModifier(modifier.getID()) != null;
        if (on && !has) {
            range.applyModifier(modifier);
        } else if (!on && has) {
            range.removeModifier(modifier.getID());
        }
    }

    public static boolean ignores(EntityLivingBase source, EntityPlayerMP receiver) {
        if (receiver.isSpectator()) {
            return false;
        }
        if (source instanceof EntityPlayer && ((EntityPlayer) source).isSpectator()
                || source.getRecursivePassengers().contains(receiver)) {
            return true;
        }
        double range = Math.min(value(source, TRANSMIT_RANGE), value(receiver, RECEIVE_RANGE));
        return source.getDistance(receiver) >= range;
    }

    public static boolean reallyFar(EntityLivingBase source, EntityPlayerMP receiver) {
        return source.getDistance(receiver) > REALLY_FAR_DISTANCE;
    }

    public static boolean chunkVisible(int chunkX, int chunkZ, EntityPlayerMP receiver, int viewDistance) {
        return Math.abs(chunkX - receiver.chunkCoordX) <= viewDistance && Math.abs(chunkZ - receiver.chunkCoordZ) <= viewDistance;
    }

    public static int connectionType(EntityLivingBase source, EntityPlayerMP receiver, int viewDistance) {
        if (source == receiver || source.ticksExisted == 0 || ignores(source, receiver)) {
            return -1;
        }
        if (reallyFar(source, receiver)) {
            return AZIMUTH;
        }
        return chunkVisible(MathHelper.floor(source.posX) >> 4, MathHelper.floor(source.posZ) >> 4, receiver, viewDistance) ? BLOCK : CHUNK;
    }

    public static float azimuth(EntityLivingBase source, EntityPlayerMP receiver) {
        double dx = receiver.posX - source.posX;
        double dz = receiver.posZ - source.posZ;
        // Vec3.rotateClockwise90 is (-z, y, x); atan2 of its z over its x.
        return (float) MathHelper.atan2(dx, -dz);
    }

    public static int teamColor(EntityLivingBase source) {
        Team team = source.getTeam();
        if (!(team instanceof ScorePlayerTeam)) {
            return -1;
        }
        TextFormatting color = ((ScorePlayerTeam) team).getColor();
        int rgb = rgb(color);
        if (rgb < 0) {
            return -1;
        }
        return rgb == 0 ? 0x303030 : rgb;
    }

    public static int rgb(TextFormatting color) {
        if (color == null || !color.isColor()) {
            return -1;
        }
        int i = color.getColorIndex();
        int j = (i >> 3 & 1) * 85;
        int r = (i >> 2 & 1) * 170 + j;
        int g = (i >> 1 & 1) * 170 + j;
        int b = (i & 1) * 170 + j;
        if (i == 6) {
            r += 85;
        }
        return r << 16 | g << 8 | b;
    }

    public static int idColor(UUID id) {
        int rgb = id.hashCode() & 0xFFFFFF;
        float[] hsb = Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        return 0xFF000000 | Color.HSBtoRGB(hsb[0], hsb[1], 0.9F) & 0xFFFFFF;
    }
}
