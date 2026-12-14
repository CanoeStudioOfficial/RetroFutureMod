package com.canoestudio.retrofutureupdateaquatic.compat;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.common.Loader;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Random;

public final class PillarCompat {

    public static final String MODID = "pillar";
    private static final String GENERATOR_TYPE = "vazkii.pillar.schema.GeneratorType";

    private PillarCompat() {
    }

    public static void loadComplete() {
        if (!Loader.isModLoaded(MODID)) {
            return;
        }
        try {
            Class<?> type = Class.forName(GENERATOR_TYPE);
            Field provider = type.getDeclaredField("provider");
            provider.setAccessible(true);
            Method inBounds = type.getDeclaredMethod("isInYBounds", Class.forName("vazkii.pillar.schema.StructureSchema"), int.class);
            inBounds.setAccessible(true);
            int wrapped = 0;
            for (Object constant : type.getEnumConstants()) {
                Rule rule = Rule.of(((Enum<?>) constant).name());
                if (rule == null) {
                    continue;
                }
                Object original = provider.get(constant);
                provider.set(constant, Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {provider.getType()},
                        new Handler(rule, original, inBounds)));
                wrapped++;
            }
            RetroFutureUpdateAquatic.LOGGER.info("Pillar's {} water rules now count water-holding blocks as water.", wrapped);
        } catch (Exception | LinkageError e) {
            RetroFutureUpdateAquatic.LOGGER.warn("Could not adjust Pillar's water rules; its surface structures can be "
                    + "built on sea floors covered with seagrass or kelp.", e);
        }
    }

    static boolean water(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof BlockLiquid || state.getMaterial() == Material.WATER
                || Waterlogging.hasWater(world, pos);
    }

    private enum Rule {
        SURFACE, UNDERWATER, ABOVE_WATER;

        static Rule of(String name) {
            for (Rule rule : values()) {
                if (rule.name().equals(name)) {
                    return rule;
                }
            }
            return null;
        }
    }

    private static final class Handler implements InvocationHandler {
        private final Rule rule;
        private final Object original;
        private final Method inBounds;

        Handler(Rule rule, Object original, Method inBounds) {
            this.rule = rule;
            this.original = original;
            this.inBounds = inBounds;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (!"getGenerationPosition".equals(method.getName()) || args == null || args.length != 4) {
                if ("equals".equals(method.getName())) {
                    return proxy == args[0];
                }
                if ("hashCode".equals(method.getName())) {
                    return System.identityHashCode(proxy);
                }
                if ("toString".equals(method.getName())) {
                    return "UpdateAquatic water rule " + this.rule + " over " + this.original;
                }
                return call(method, args);
            }
            Object schema = args[0];
            World world = (World) args[2];
            BlockPos pos = (BlockPos) args[3];
            switch (this.rule) {
                case SURFACE: {
                    // Pillar's rule, then refuse the spot if it holds water.
                    BlockPos found = (BlockPos) call(method, args);
                    return found != null && water(world, found) ? null : found;
                }
                case UNDERWATER: {
                    // Pillar's rule (its x == 0 refusal included) with "holds water" above the floor.
                    BlockPos floor = topSolid(world, pos);
                    return floor.getX() != 0 && water(world, floor.up()) ? floor : null;
                }
                default: {
                    // ABOVE_WATER: above the topmost block holding water, then Pillar's y bounds.
                    BlockPos top = topWater(world, pos);
                    return top.getX() != 0 && (Boolean) this.inBounds.invoke(null, schema, top.getY()) ? top : null;
                }
            }
        }

        private Object call(Method method, Object[] args) throws Throwable {
            try {
                return method.invoke(this.original, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        }
    }

    static BlockPos topSolid(World world, BlockPos pos) {
        Chunk chunk = world.getChunk(pos);
        BlockPos at = new BlockPos(pos.getX(), chunk.getTopFilledSegment() + 16, pos.getZ());
        while (at.getY() >= 0) {
            BlockPos below = at.down();
            IBlockState state = chunk.getBlockState(below);
            if (state.isOpaqueCube() && !state.getBlock().isLeaves(state, world, below)
                    && !state.getBlock().isFoliage(world, below)) {
                break;
            }
            at = below;
        }
        return at;
    }

    static BlockPos topWater(World world, BlockPos pos) {
        Chunk chunk = world.getChunk(pos);
        BlockPos at = new BlockPos(pos.getX(), chunk.getTopFilledSegment() + 16, pos.getZ());
        while (at.getY() >= 0) {
            BlockPos below = at.down();
            if (chunk.getBlockState(below).getBlock() instanceof BlockLiquid || water(world, below)) {
                return at;
            }
            at = below;
        }
        return at;
    }
}
