package com.canoestudio.retrofuturegamedrops.camps;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public final class LootOrigin {

    private static final ThreadLocal<TileEntity> CURRENT = new ThreadLocal<TileEntity>();

    private LootOrigin() {
    }

    public static void enter(TileEntity container) {
        CURRENT.set(container);
    }

    public static void exit() {
        CURRENT.remove();
    }

    @Nullable
    static BlockPos of(@Nullable World world) {
        TileEntity te = CURRENT.get();
        return te == null || world == null || te.getWorld() != world ? null : te.getPos();
    }
}
