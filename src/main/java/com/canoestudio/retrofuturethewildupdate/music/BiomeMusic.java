package com.canoestudio.retrofuturethewildupdate.music;

import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.common.Content;
import com.canoestudio.retrofuturethewildupdate.common.Owners;

import net.minecraft.init.Biomes;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

@Mod.EventBusSubscriber(modid = RetroFutureWildUpdate.MOD_ID)
public final class BiomeMusic {

    public enum Region {
        NONE, SWAMP, DEEP_DARK
    }

    public static final class Choice {
        public final SoundEvent event;
        public final int minDelay;
        public final int maxDelay;
        public final boolean replaceCurrent;

        Choice(SoundEvent event, int minDelay, int maxDelay, boolean replaceCurrent) {
            this.event = event;
            this.minDelay = minDelay;
            this.maxDelay = maxDelay;
            this.replaceCurrent = replaceCurrent;
        }

        @Override
        public String toString() {
            return this.event.getRegistryName() + "[" + this.minDelay + "-" + this.maxDelay + (this.replaceCurrent ? ", replaces" : "") + "]";
        }
    }

    public static final SoundEvent SWAMP = sound("music.overworld.swamp");
    public static final SoundEvent DEEP_DARK = sound("music.overworld.deep_dark");

    private BiomeMusic() {
    }

    private static SoundEvent sound(String name) {
        SoundEvent event = new SoundEvent(Content.id(name));
        event.setRegistryName(Content.id(name));
        return event;
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        event.getRegistry().registerAll(SWAMP, DEEP_DARK);
    }

    public static Choice game(SoundEvent event) {
        return new Choice(event, 12000, 24000, false);
    }

    @Nullable
    public static Choice track(Region region) {
        switch (region) {
            case SWAMP:
                return game(SWAMP);
            case DEEP_DARK:
                return game(DEEP_DARK);
            default:
                return null;
        }
    }

    @Nullable
    public static Choice choose(boolean gameMusic, SoundEvent chosen, boolean chosenReplaces, @Nullable SoundEvent underWater,
                                Region region, boolean ourPlaying) {
        if (!gameMusic || chosen == underWater && underWater != null) {
            return null;
        }
        Choice track = track(region);
        if (track != null) {
            return track;
        }
        // Walking out: 1.19's game music lets the playing track finish, where 1.12.2's own would cut it off.
        return ourPlaying && chosenReplaces ? new Choice(chosen, 12000, 24000, false) : null;
    }

    public static Region of(@Nullable Biome biome) {
        if (biome == null) {
            return Region.NONE;
        }
        if (biome == Biomes.SWAMPLAND || biome == Biomes.MUTATED_SWAMPLAND || Content.id("mangrove_swamp").equals(biome.getRegistryName())) {
            return Region.SWAMP;
        }
        return Content.id("deep_dark").equals(biome.getRegistryName()) ? Region.DEEP_DARK : Region.NONE;
    }

    // --- where the player is ---------------------------------------------------------------------

    private static boolean looked;
    @Nullable
    private static Method ccActive, ccBiome;
    private static int ccSwamp = -2, ccMangrove = -2, ccDeepDark = -2;

    public static Region at(World world, BlockPos pos) {
        lookUp();
        if (ccActive != null) {
            try {
                if ((Boolean) ccActive.invoke(null, world)) {
                    return ofModern((Integer) ccBiome.invoke(null, world, pos.getX(), pos.getY(), pos.getZ()));
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                ccActive = null;
            }
        }
        return of(com.canoestudio.retrofuturecore.worldgen.UndergroundBiomes.biomeAt(world, pos));
    }

    public static Region ofModern(int id) {
        lookUp();
        if (id < 0) {
            return Region.NONE;
        }
        if (id == ccSwamp || id == ccMangrove) {
            return Region.SWAMP;
        }
        return id == ccDeepDark ? Region.DEEP_DARK : Region.NONE;
    }

    private static synchronized void lookUp() {
        if (looked) {
            return;
        }
        looked = true;
        if (!Loader.isModLoaded(Owners.CAVES_AND_CLIFFS)) {
            return;
        }
        try {
            Class<?> client = Class.forName("com.canoestudio.retrofuturelushcave.terrain.ClientBiomes");
            Class<?> ids = Class.forName("com.canoestudio.retrofuturelushcave.terrain.core.Biomes");
            ccSwamp = ids.getField("SWAMP").getInt(null);
            ccMangrove = ids.getField("MANGROVE_SWAMP").getInt(null);
            ccDeepDark = ids.getField("DEEP_DARK").getInt(null);
            ccBiome = client.getMethod("biome", World.class, int.class, int.class, int.class);
            ccActive = client.getMethod("active", World.class);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            ccActive = null;
            RetroFutureWildUpdate.LOGGER.info("Biome music: Caves & Cliffs' 1.18 biomes not readable; column biomes only.");
        }
    }

    public static boolean modernIds() {
        lookUp();
        return ccActive != null;
    }
}
