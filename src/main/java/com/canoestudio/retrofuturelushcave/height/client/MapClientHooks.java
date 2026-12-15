package com.canoestudio.retrofuturelushcave.height.client;

import com.canoestudio.retrofuturelushcave.height.Heights;
import com.canoestudio.retrofuturelushcave.height.compat.MapHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

public final class MapClientHooks {

    private MapClientHooks() {
    }

    public static int bottom() {
        return Heights.minY(Minecraft.getMinecraft().world);
    }

    public static int top() {
        return Heights.topY(Minecraft.getMinecraft().world);
    }

    public static int bottomLayer() {
        return bottom() >> 4;
    }

    public static int topLayer() {
        return top() >> 4;
    }

    private static boolean tall() {
        return Heights.isTall(Minecraft.getMinecraft().world);
    }

    // ---------------------------------------------------------------------------------------------
    // Heights kept in one byte (VoxelMap 1.9, MapWriter). A byte holds 256 of a tall world's 384 heights, so it keeps
    // y & 255 and is read back as the height with that byte nearest to a known one.
    // ---------------------------------------------------------------------------------------------

    public static int packY(int y) {
        return tall() ? MapHooks.packByte(y, false) : y & 255;
    }

    public static int packSolidY(int y) {
        return tall() ? MapHooks.packByte(y, true) : y;
    }

    public static int difference(int a, int b) {
        return tall() ? (byte) (a - b) : a - b;
    }

    public static int near(int packed, int y) {
        return tall() ? y - (byte) (y - packed) : packed;
    }

    public static int surfaceAt(int packed, int x, int z) {
        World world = Minecraft.getMinecraft().world;
        if (Heights.isTall(world)) {
            int y = world.getHeight(x, z);
            if (Math.abs((byte) (y - packed)) <= 1) {
                return y;
            }
        }
        return packed;
    }

    // ---------------------------------------------------------------------------------------------
    // VoxelMap
    // ---------------------------------------------------------------------------------------------

    public static int seen(int height) {
        return tall() ? height == 0 || height == -1 ? 0 : 1 : height;
    }

    public static int solidHeight() {
        return tall() ? Integer.MIN_VALUE : 255;
    }
}
