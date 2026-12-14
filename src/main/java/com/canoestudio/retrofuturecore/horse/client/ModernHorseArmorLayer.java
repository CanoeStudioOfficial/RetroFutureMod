package com.canoestudio.retrofuturecore.horse.client;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

import org.apache.logging.log4j.Level;

import com.canoestudio.retrofuturecore.util.RetroFutureCheck;
import com.canoestudio.retrofuturecore.util.ModOwner;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.HorseArmorType;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
class ModernHorseArmorLayer implements LayerRenderer<AbstractHorse> {

    static final ResourceLocation LEATHER = new ResourceLocation("retrofuturecore", "textures/entity/horse/armor/horse_armor_leather.png");
    static final ResourceLocation NETHERITE = new ResourceLocation("retrofuturecore", "textures/entity/horse/armor/horse_armor_netherite.png");
    private static final int LEATHER_DEFAULT = 0xA06540;

    @Nullable
    private static DataParameter<ItemStack> armorStack;
    private static boolean looked;
    private static final Set<Item> UNFIT = new HashSet<Item>();

    private final ModernHorseRender renderer;
    private final ModernHorseModel model = new ModernHorseModel(0.1F);

    ModernHorseArmorLayer(ModernHorseRender renderer) {
        this.renderer = renderer;
    }

    @Override
    public void doRenderLayer(AbstractHorse entity, float limbSwing, float limbSwingAmount, float partialTicks,
                              float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        if (!(entity instanceof EntityHorse)) {
            return;
        }
        EntityHorse horse = (EntityHorse) entity;
        ItemStack stack = armor(horse);
        ResourceLocation texture = texture(horse, stack);
        if (texture == null || texture != LEATHER && !asLayer()) {
            // Baked into the horse's texture (ModernHorseRender), as before 1.14.
            return;
        }
        this.model.setModelAttributes(this.renderer.getMainModel());
        this.model.setLivingAnimations(horse, limbSwing, limbSwingAmount, partialTicks);
        this.renderer.bindTexture(texture);
        if (texture == LEATHER) {
            int color = leatherColor(stack);
            GlStateManager.color((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
        } else {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
        this.model.render(horse, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static java.lang.reflect.Method villageArmorLayer;
    private static boolean villageLooked;

    static boolean asLayer() {
        if (!villageLooked) {
            villageLooked = true;
            if (net.minecraftforge.fml.common.Loader.isModLoaded("retrofuturevillageandpillage")) {
                try {
                    villageArmorLayer = Class.forName("com.canoestudio.retrofuturevillageandpillage.mechanics.client.HorseArmorClient")
                            .getMethod("active");
                } catch (ReflectiveOperationException | RuntimeException e) {
                    RetroFutureCheck.failedOnce("horse-armor-layer", "horse armor: could not ask Village & Pillage Backport"
                            + " whether horse armor is a layer; it is, as in 1.14", e);
                }
            }
        }
        if (villageArmorLayer != null) {
            try {
                return (Boolean) villageArmorLayer.invoke(null);
            } catch (ReflectiveOperationException | RuntimeException e) {
                villageArmorLayer = null;
            }
        }
        return com.canoestudio.retrofuturecore.presentation.Presentation.installedNewest().isAtLeast("1.14");
    }

    @Nullable
    static ResourceLocation texture(EntityHorse horse, ItemStack stack) {
        HorseArmorType type;
        if (stack.isEmpty()) {
            // A vanilla server syncs only the armor type.
            type = horse.getHorseArmorType();
        } else {
            Item item = stack.getItem();
            if (item == Items.IRON_HORSE_ARMOR) {
                type = HorseArmorType.IRON;
            } else if (item == Items.GOLDEN_HORSE_ARMOR) {
                type = HorseArmorType.GOLD;
            } else if (item == Items.DIAMOND_HORSE_ARMOR) {
                type = HorseArmorType.DIAMOND;
            } else if (item.getRegistryName() != null && "leather_horse_armor".equals(item.getRegistryName().getPath())) {
                return LEATHER;
            } else if (item.getRegistryName() != null && "netherite_horse_armor".equals(item.getRegistryName().getPath())) {
                return NETHERITE;
            } else {
                return modded(horse, stack);
            }
        }
        switch (type) {
            case IRON:
                return vanilla("iron");
            case GOLD:
                return vanilla("gold");
            case DIAMOND:
                return vanilla("diamond");
            default:
                return null;
        }
    }

    private static ResourceLocation vanilla(String name) {
        return new ResourceLocation("textures/entity/horse/armor/horse_armor_" + name + ".png");
    }

    @Nullable
    private static ResourceLocation modded(EntityLiving horse, ItemStack stack) {
        String name = stack.getItem().getHorseArmorTexture(horse, stack);
        if (name == null) {
            return null;
        }
        ResourceLocation location = new ResourceLocation(name);
        if ("minecraft".equals(location.getNamespace()) && location.getPath().startsWith("textures/entity/horse/armor/horse_armor_")) {
            // A vanilla armor's texture under another item: the modern pack serves 1.14's.
            return location;
        }
        if (UNFIT.add(stack.getItem())) {
            RetroFutureCheck.log(Level.INFO, "horse-armor:" + stack.getItem().getRegistryName(), "horse armor "
                    + stack.getItem().getRegistryName() + " from " + ModOwner.ofClass(stack.getItem().getClass())
                    + " has a texture for 1.12.2's horse model (" + name + "), which does not fit the newer one; RetroFutureCore"
                    + " does not draw it on the newer horse model. Turn off Core's modern textures to see it.");
        }
        return null;
    }

    private static int leatherColor(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey("display", 10) && tag.getCompoundTag("display").hasKey("color", 3)) {
            return tag.getCompoundTag("display").getInteger("color");
        }
        return LEATHER_DEFAULT;
    }

    @SuppressWarnings("unchecked")
    static ItemStack armor(EntityHorse horse) {
        if (!looked) {
            looked = true;
            try {
                Field field = ReflectionHelper.findField(EntityHorse.class, "HORSE_ARMOR_STACK");
                field.setAccessible(true);
                armorStack = (DataParameter<ItemStack>) field.get(null);
            } catch (Exception e) {
                RetroFutureCheck.failedOnce("horse-armor-stack", "horse armor: no HORSE_ARMOR_STACK on EntityHorse; only"
                        + " vanilla armor types are drawn on the newer horse model", e);
            }
        }
        return armorStack == null ? ItemStack.EMPTY : horse.getDataManager().get(armorStack);
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
