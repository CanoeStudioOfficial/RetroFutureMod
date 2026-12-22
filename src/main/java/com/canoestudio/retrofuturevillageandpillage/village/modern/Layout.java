package com.canoestudio.retrofuturevillageandpillage.village.modern;

import net.minecraft.nbt.NBTTagCompound;

/**
 * Which version's files and rules a village or outpost is laid out and built with. Each piece saves its own, so one
 * already laid out is finished as it was begun.
 */
public enum Layout {
    /** 1.14.4, on 1.12.2's terrain. */
    V1_14,
    /**
     * 1.18.2, on 1.18 terrain before 26.3's layout was ported. Only villages saved then still use it: nothing new is
     * laid out this way.
     */
    V1_18,
    /** 26.3, on 1.18 terrain. */
    V26_3;

    /** @return true for the versions that list a template's jigsaws by y, x, z and seed the processors as 1.18.2 does */
    boolean modern() {
        return this != V1_14;
    }

    /** "Modern" alone is 1.18.2's, as saved before there was a third layout. */
    void write(NBTTagCompound tag) {
        if (modern()) {
            tag.setBoolean("Modern", true);
        }
        if (this == V26_3) {
            tag.setString("Layout", "26.3");
        }
    }

    static Layout read(NBTTagCompound tag) {
        if ("26.3".equals(tag.getString("Layout"))) {
            return V26_3;
        }
        return tag.getBoolean("Modern") ? V1_18 : V1_14;
    }
}
