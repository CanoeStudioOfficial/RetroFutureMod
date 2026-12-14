package com.canoestudio.retrofuturevillageandpillage.block;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapData;

import javax.annotation.Nullable;

public final class MapLocking {

    public static final int LOCKED_DIMENSION = 0x4C4F434B;

    public static final String LOCKED_TAG = "retrofuturevillageandpillage:locked";

    static final String LOCK_REQUEST = "retrofuturevillageandpillage:lock";

    private MapLocking() {
    }

    public static boolean isLocked(ItemStack stack, @Nullable MapData data) {
        if (data != null && data.dimension == LOCKED_DIMENSION) {
            return true;
        }
        return stack.hasTagCompound() && stack.getTagCompound().getBoolean(LOCKED_TAG);
    }

    static ItemStack lockRequest(ItemStack map) {
        ItemStack request = map.copy();
        request.setCount(1);
        if (!request.hasTagCompound()) {
            request.setTagCompound(new NBTTagCompound());
        }
        request.getTagCompound().setBoolean(LOCK_REQUEST, true);
        request.getTagCompound().setBoolean(LOCKED_TAG, true);
        return request;
    }

    static void complete(ItemStack stack, World world) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.getBoolean(LOCK_REQUEST)) {
            return;
        }
        tag.removeTag(LOCK_REQUEST);
        if (world.isRemote) {
            return;
        }

        MapData source = ((net.minecraft.item.ItemMap) stack.getItem()).getMapData(stack, world);
        if (source == null || source.dimension == LOCKED_DIMENSION) {
            return;
        }

        int id = world.getUniqueDataId("map");
        String name = "map_" + id;
        MapData locked = new MapData(name);
        locked.xCenter = source.xCenter;
        locked.zCenter = source.zCenter;
        locked.scale = source.scale;
        locked.trackingPosition = source.trackingPosition;
        locked.unlimitedTracking = source.unlimitedTracking;
        locked.dimension = LOCKED_DIMENSION;
        System.arraycopy(source.colors, 0, locked.colors, 0, source.colors.length);
        locked.markDirty();
        world.setData(name, locked);

        stack.setItemDamage(id);
    }
}
