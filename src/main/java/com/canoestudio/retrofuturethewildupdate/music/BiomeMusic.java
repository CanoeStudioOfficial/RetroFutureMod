package com.canoestudio.retrofuturethewildupdate.music;

import com.canoestudio.retrofuturecore.util.ModIds;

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

/**
 * 1.19's biome music (22w16a): the swamp and the mangrove swamp play {@code music.overworld.swamp} (<i>Aerie</i>,
 * <i>Firebugs</i>, <i>Labyrinthine</i>), the deep dark {@code music.overworld.deep_dark} (<i>Ancestry</i>), each
 * as 1.19's {@code Musics.createGameMusic}: 10 to 20 minutes apart, never cutting off another track. The tracks and
 * volumes are 1.19.4's {@code sounds.json} (0.4 for the swamp's three, since 1.19.3; 1.0 for <i>Ancestry</i>).
 *
 * <p>The choosing rule alone lives here, in common code, so the server-side self-test checks it; the client hands
 * it to RetroFutureCore's music ticker as the step "1.19 biome music" ({@code music.client.BiomeMusicClient}).
 *
 * <p>Where: 1.19 reads the biome at the camera's block. In a world with Caves &amp; Cliffs' 1.18 terrain that is its
 * client copy of the 3D biomes ({@code terrain.ClientBiomes}, by reflection), which is the only place the deep
 * dark exists; anywhere else the column's biome (RetroFutureCore's {@code UndergroundBiomes.biomeAt}): 1.12.2's
 * swamp and swamp hills, which 1.18 folded into the swamp, and the mangrove swamp.
 */
@Mod.EventBusSubscriber(modid = RetroFutureWildUpdate.MOD_ID)
public final class BiomeMusic {

    /** 1.19's music biomes. */
    public enum Region {
        NONE, SWAMP, DEEP_DARK
    }

    /** 1.19's {@code Music}, as Core's ticker takes it. */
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

    /** 1.19's {@code Musics.createGameMusic}. */
    public static Choice game(SoundEvent event) {
        return new Choice(event, 12000, 24000, false);
    }

    /** @return the region's track, or null for none */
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

    /**
     * 1.19's change to the choice made so far (the last line of {@code Minecraft.getSituationalMusic},
     * {@code biome.getBackgroundMusic().orElse(Musics.GAME)}).
     *
     * @param gameMusic    true where 1.12.2 would play its game music: not creative flying, the nether, the End or a
     *                     dimension's own music, which all come before the biome's in 1.19
     * @param chosen       the track the earlier versions chose (1.13's underwater music stays)
     * @param underWater   1.13's underwater music event, or null
     * @param region       the music biome at the player
     * @param ourPlaying   true while one of these biomes' tracks is playing
     * @return the track to play instead, or null to leave the choice alone
     */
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

    /** @return the region of a 1.12.2 column biome */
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

    /** @return the music biome at a block of the client's world (cheap: asked every client tick) */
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

    /** @return the region of a Caves &amp; Cliffs 1.18 terrain biome id */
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
        if (!ModIds.loaded(Owners.CAVES_AND_CLIFFS)) {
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

    /** For the tests: whether the 1.18 terrain's biome ids were found. */
    public static boolean modernIds() {
        lookUp();
        return ccActive != null;
    }
}
