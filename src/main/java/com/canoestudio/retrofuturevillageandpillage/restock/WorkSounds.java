package com.canoestudio.retrofuturevillageandpillage.restock;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.compat.FutureMc;
import com.canoestudio.retrofuturevillageandpillage.block.ModSounds;
import com.canoestudio.retrofuturevillageandpillage.job.JobSite;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;

public final class WorkSounds {

    private WorkSounds() {
    }

    static void playFor(EntityVillager villager) {
        BlockPos pos = JobSite.validated(villager);
        if (pos == null) {
            return;
        }

        IBlockState state = villager.world.getBlockState(pos);
        SoundEvent sound = forCareer(villager);
        if (sound == null) {
            sound = forBlock(state, villager, pos);
        }

        if (sound != null) {
            villager.world.playSound(null, pos, sound, SoundCategory.BLOCKS, 1.0F, 1.0F);
        }
    }

    private static final java.util.Map<String, String> PROFESSIONS = new java.util.HashMap<String, String>();

    static {
        for (String same : new String[]{"farmer", "fisherman", "shepherd", "fletcher", "librarian", "cartographer",
                "cleric", "butcher", com.canoestudio.retrofuturevillageandpillage.job.MasonCareer.NAME}) {
            PROFESSIONS.put(same, same);
        }
        PROFESSIONS.put("armor", "armorer");
        PROFESSIONS.put("weapon", "weaponsmith");
        PROFESSIONS.put("tool", "toolsmith");
        PROFESSIONS.put("leather", "leatherworker");
    }

    @Nullable
    private static SoundEvent forCareer(EntityVillager villager) {
        String name = modernProfession(villager);
        return name == null ? null : ModSounds.WORK.get(name);
    }

    @Nullable
    public static String modernProfession(EntityVillager villager) {
        net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerCareer career = careerOf(villager);
        return career == null ? null : PROFESSIONS.get(career.getName());
    }

    @Nullable
    public static net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerCareer careerOf(
            EntityVillager villager) {
        try {
            net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerProfession profession =
                    villager.getProfessionForge();
            int career = com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess.getCareerId(villager);
            if (profession == null || career <= 0) {
                return null;
            }
            return profession.getCareer(career - 1);
        } catch (RuntimeException e) {
            // An out-of-range career, which a mod reassigning professions can cause.
            return null;
        }
    }

    @Nullable
    private static SoundEvent forBlock(IBlockState state, EntityVillager villager, BlockPos pos) {
        ResourceLocation name = state.getBlock().getRegistryName();

        // Future MC names its workstations exactly as this mod and 1.14 do, so its loom can sound like
        // a loom without this knowing anything more about it.
        if (name != null && (RetroFutureVillageAndPillage.MOD_ID.equals(name.getNamespace())
                || FutureMc.MOD_ID.equals(name.getNamespace()))) {
            SoundEvent ours = ofOurs(name.getPath());
            if (ours != null) {
                return ours;
            }
        }

        return state.getBlock().getSoundType(state, villager.world, pos, villager).getHitSound();
    }

    @Nullable
    private static SoundEvent ofOurs(String name) {
        if ("lectern".equals(name)) {
            return ModSounds.bookPageTurn;
        }
        if ("grindstone".equals(name)) {
            return ModSounds.grindstoneUse;
        }
        if ("cartography_table".equals(name)) {
            return ModSounds.cartographyTableUse;
        }
        if ("loom".equals(name)) {
            return ModSounds.loomSelectPattern;
        }
        if ("stonecutter".equals(name)) {
            return ModSounds.stonecutterUse;
        }

        return null;
    }
}
