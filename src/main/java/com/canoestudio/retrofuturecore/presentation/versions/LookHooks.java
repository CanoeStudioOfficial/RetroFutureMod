package com.canoestudio.retrofuturecore.presentation.versions;

import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

public final class LookHooks {

    public static volatile int pickedChanged;

    private LookHooks() {
    }

    public static float damageTilt(float degrees) {
        return Look119.DAMAGE_TILT.isShown() ? degrees * (float) Look119.DAMAGE_TILT.get() : degrees;
    }

    public static long glintTime(long millis) {
        return Look119.GLINT_SPEED.isShown() ? (long) (millis * Look119.GLINT_SPEED.get()) : millis;
    }

    public static int glintColor(int argb) {
        if (!Look119.GLINT_STRENGTH.isShown()) {
            return argb;
        }
        float s = (float) Look119.GLINT_STRENGTH.get();
        int r = Math.round(((argb >> 16) & 0xFF) * s);
        int g = Math.round(((argb >> 8) & 0xFF) * s);
        int b = Math.round((argb & 0xFF) * s);
        return (argb & 0xFF000000) | r << 16 | g << 8 | b;
    }

    public static float glintComponent(float c) {
        return Look119.GLINT_STRENGTH.isShown() ? c * (float) Look119.GLINT_STRENGTH.get() : c;
    }

    public static float glintTicks(float ticks) {
        return Look119.GLINT_SPEED.isShown() ? ticks * (float) Look119.GLINT_SPEED.get() : ticks;
    }

    public static ItemStack pickedBlock(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound() || !Presentation.isAtLeast(LookArea.INVENTORY, "1.20.5")) {
            return stack;
        }
        NBTTagCompound tag = stack.getTagCompound();
        boolean changed = false;
        if (tag.hasKey("display", Constants.NBT.TAG_COMPOUND)) {
            NBTTagCompound display = tag.getCompoundTag("display");
            NBTTagList lore = display.getTagList("Lore", Constants.NBT.TAG_STRING);
            if (lore.tagCount() == 1 && "(+NBT)".equals(lore.getStringTagAt(0))) {
                display.removeTag("Lore");
                changed = true;
            }
            if (display.isEmpty()) {
                tag.removeTag("display");
            }
        }
        NBTTagCompound block = tag.getCompoundTag("BlockEntityTag");
        if (block.hasKey("CustomName", Constants.NBT.TAG_STRING) && !block.getString("CustomName").isEmpty() && !stack.hasDisplayName()) {
            stack.setStackDisplayName(block.getString("CustomName"));
            changed = true;
        }
        if (changed) {
            pickedChanged++;
        }
        return stack;
    }
}
