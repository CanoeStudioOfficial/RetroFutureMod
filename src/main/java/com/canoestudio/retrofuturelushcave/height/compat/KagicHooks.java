package com.canoestudio.retrofuturelushcave.height.compat;

import com.canoestudio.retrofuturelushcave.height.Heights;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

public final class KagicHooks {

    static final int FLOOR = 5;
    static final int DEPTH_MIN = FLOOR + 1;

    private KagicHooks() {
    }

    public static int injectorFloor(World world) {
        return Heights.minY(world) + FLOOR;
    }

    public static int seedTaken(World world) {
        return Heights.isTall(world) ? 1024 : 256;
    }

    public static int depthY(int y, World world) {
        return Heights.isTall(world) ? Math.max(y, DEPTH_MIN) : y;
    }

    public static double meteorY(Entity ruby) {
        return Heights.maxY(ruby.world);
    }

    public static double meteorY(ICommandSender sender) {
        return Heights.maxY(sender.getEntityWorld());
    }

    public static int meteorTop(ICommandSender sender) {
        return Heights.maxY(sender.getEntityWorld());
    }
}
