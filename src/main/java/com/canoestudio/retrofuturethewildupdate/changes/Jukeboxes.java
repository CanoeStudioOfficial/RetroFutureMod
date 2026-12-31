package com.canoestudio.retrofuturethewildupdate.changes;

import com.canoestudio.retrofuturecore.datapack.registry.JukeboxSongs;
import com.canoestudio.retrofuturethewildupdate.ModConfig;

import net.minecraft.block.BlockJukebox.TileEntityJukebox;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import javax.annotation.Nullable;

/**
 * 1.19.4's jukebox: a note above it every second while a disc plays, a redstone signal of 15 (patch P5 reads
 * {@link #isPlaying}), an end to the song, and discs through hoppers and droppers. RetroFutureCore runs it
 * ({@code mechanics.Jukeboxes}), as it does for data packs' songs; this turns it on for every disc. A jukebox saved by
 * an older version goes on where it was.
 */
public final class Jukeboxes {

    private Jukeboxes() {
    }

    /** Pre-init. */
    static void init() {
        com.canoestudio.retrofuturecore.mechanics.Jukeboxes.modernDiscs(Jukeboxes::active);
    }

    static boolean active() {
        return ChangesHooks.on(ModConfig.changes.jukeboxes);
    }

    /** @return the song's length in ticks, or -1 for a disc whose length is unknown (it plays until taken out) */
    public static int lengthInTicks(Item item) {
        return JukeboxSongs.lengthTicks(new ItemStack(item));
    }

    /** @return true while the tile's disc is playing (1.19.4's {@code isRecordPlaying}) */
    public static boolean isPlaying(@Nullable TileEntity te) {
        return com.canoestudio.retrofuturecore.mechanics.Jukeboxes.isPlaying(te);
    }

    /** One tick of 1.19.4's {@code JukeboxBlockEntity.tick}. */
    public static void tick(TileEntityJukebox te) {
        com.canoestudio.retrofuturecore.mechanics.Jukeboxes.tick(te);
    }
}
