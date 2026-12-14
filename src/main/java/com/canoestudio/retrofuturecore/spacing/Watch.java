package com.canoestudio.retrofuturecore.spacing;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;

final class Watch {

    static final int REACH = 7;
    private static final int SIDE = 2 * REACH + 1;

    @Nullable
    private static Field dirty;
    private static boolean failed;

    private final Chunk[] around = new Chunk[SIDE * SIDE];
    private final boolean[] was = new boolean[SIDE * SIDE];
    @Nullable
    private final Field f;

    private Watch(@Nullable Field f) {
        this.f = f;
    }

    static Watch begin(IChunkProvider provider, int chunkX, int chunkZ) {
        Watch w = new Watch(field());
        if (w.f != null) {
            for (int i = 0; i < w.around.length; i++) {
                Chunk c = provider.getLoadedChunk(chunkX - REACH + i % SIDE, chunkZ - REACH + i / SIDE);
                if (c != null) {
                    try {
                        w.was[i] = w.f.getBoolean(c);
                        w.f.setBoolean(c, false);
                        w.around[i] = c;
                    } catch (IllegalAccessException ignored) {
                        // Left unwatched.
                    }
                }
            }
        }
        return w;
    }

    boolean end() {
        if (this.f == null) {
            return true;
        }
        boolean built = false;
        for (int i = 0; i < this.around.length; i++) {
            Chunk c = this.around[i];
            if (c != null) {
                try {
                    boolean now = this.f.getBoolean(c);
                    built |= now;
                    this.f.setBoolean(c, this.was[i] || now);
                } catch (IllegalAccessException ignored) {
                    // Read in begin.
                }
            }
        }
        return built;
    }

    @Nullable
    private static synchronized Field field() {
        if (dirty == null && !failed) {
            try {
                dirty = ReflectionHelper.findField(Chunk.class, "dirty", "field_76643_l");
            } catch (RuntimeException e) {
                failed = true;
                RetroFutureCore.LOGGER.warn("Structure spacing: chunks' changed flag could not be read; every start is logged as built.");
            }
        }
        return dirty;
    }
}
