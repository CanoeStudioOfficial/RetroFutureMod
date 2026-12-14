package com.canoestudio.retrofuturecore.smithing.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ArmorStandPreview {

    public static final float VANILLA_YAW = 210.0F;

    private EntityArmorStand stand;
    private World standWorld;
    private ItemStack shown = ItemStack.EMPTY;

    public void dress(ItemStack stack) {
        EntityArmorStand e = stand();
        if (e == null || ItemStack.areItemStacksEqual(stack, this.shown)) {
            return;
        }
        this.shown = stack.copy();
        for (EntityEquipmentSlot s : EntityEquipmentSlot.values()) {
            e.setItemStackToSlot(s, ItemStack.EMPTY);
        }
        if (!stack.isEmpty()) {
            ItemStack copy = stack.copy();
            if (stack.getItem() instanceof ItemArmor) {
                e.setItemStackToSlot(((ItemArmor) stack.getItem()).armorType, copy);
            } else {
                e.setItemStackToSlot(EntityEquipmentSlot.OFFHAND, copy);
            }
        }
    }

    private EntityArmorStand stand() {
        World world = Minecraft.getMinecraft().world;
        if (world == null) {
            return null;
        }
        if (this.stand == null || this.standWorld != world) {
            this.stand = new EntityArmorStand(world);
            NBTTagCompound tag = new NBTTagCompound();
            tag.setBoolean("NoBasePlate", true);
            tag.setBoolean("ShowArms", true);
            this.stand.readEntityFromNBT(tag);
            this.standWorld = world;
            this.shown = ItemStack.EMPTY;
        }
        return this.stand;
    }

    public void draw(int x, int y, int scale, float yaw) {
        EntityArmorStand e = stand();
        if (e == null) {
            return;
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableColorMaterial();
        GlStateManager.enableDepth();
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, 50.0F);
        GlStateManager.scale((float) scale, (float) scale, (float) -scale);
        GlStateManager.rotate(25.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(135.0F, 0.0F, 1.0F, 0.0F);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.rotate(-135.0F, 0.0F, 1.0F, 0.0F);
        e.renderYawOffset = e.prevRenderYawOffset = yaw;
        e.rotationYaw = e.prevRotationYaw = yaw;
        e.rotationYawHead = e.prevRotationYawHead = yaw;
        e.rotationPitch = e.prevRotationPitch = 25.0F;
        RenderManager rm = Minecraft.getMinecraft().getRenderManager();
        rm.setPlayerViewY(180.0F);
        rm.setRenderShadow(false);
        rm.renderEntity(e, 0.0D, 0.0D, 0.0D, 0.0F, 1.0F, false);
        rm.setRenderShadow(true);
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
    }
}
