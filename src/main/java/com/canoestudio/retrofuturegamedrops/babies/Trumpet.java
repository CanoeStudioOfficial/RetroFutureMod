package com.canoestudio.retrofuturegamedrops.babies;

import com.canoestudio.retrofuturecore.copper.Oxidation;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;

import net.minecraft.block.Block;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.world.NoteBlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureGameDrops.MOD_ID)
public final class Trumpet {

    private static final String[] SOUNDS = {"block.note_block.trumpet", "block.note_block.trumpet_exposed",
            "block.note_block.trumpet_weathered", "block.note_block.trumpet_oxidized"};

    private Trumpet() {
    }

    public static int stage(Block below) {
        if (!Oxidation.isCopper(below)) {
            return -1;
        }
        Block plain = Oxidation.unwaxed(below);
        if (plain == null) {
            plain = below;
        }
        int stage = Oxidation.stage(plain);
        if (stage < 0) {
            return -1;
        }
        ResourceLocation first = Oxidation.first(plain).getRegistryName();
        return first != null && trumpetShape(first.getPath()) ? stage : -1;
    }

    static boolean trumpetShape(String path) {
        return path.equals("copper_block") || path.equals("copper") || path.equals("cut_copper")
                || path.equals("chiseled_copper") || path.endsWith("cut_copper_slab") || path.equals("cut_copper_stairs");
    }

    @SubscribeEvent
    public static void onNote(NoteBlockEvent.Play event) {
        if (!BabiesContent.on()) {
            return;
        }
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        int stage = stage(world.getBlockState(pos.down()).getBlock());
        if (stage < 0) {
            return;
        }
        event.setCanceled(true);
        if (!(world instanceof WorldServer)) {
            return;
        }
        int note = event.getVanillaNoteId();
        SoundEvent sound = BabiesContent.sound(SOUNDS[stage]);
        if (sound != null) {
            float pitch = (float) Math.pow(2.0D, (note - 12) / 12.0D);
            world.playSound(null, pos, sound, SoundCategory.RECORDS, 3.0F, pitch);
        }
        // BlockNote.eventReceived's particle; count 0 sends the offset as its speed, the note's color.
        ((WorldServer) world).spawnParticle(EnumParticleTypes.NOTE, pos.getX() + 0.5D, pos.getY() + 1.2D,
                pos.getZ() + 0.5D, 0, note / 24.0D, 0.0D, 0.0D, 1.0D);
    }
}
