package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class VillagerSkin {

    private static final String ROOT = "retrofuturevillageandpillage";

    public static final ResourceLocation BASE =
            new ResourceLocation(ROOT, "textures/entity/villager/villager.png");

    private static final Map<String, ResourceLocation> PROFESSIONS = new HashMap<String, ResourceLocation>();

    static {
        // Names as registered in VillagerRegistry's vanilla careers. Three of them are abbreviated
        // there - "armor", "weapon" and "tool" - where 1.14 spells them out.
        profession("farmer", "farmer");
        profession("fisherman", "fisherman");
        profession("shepherd", "shepherd");
        profession("fletcher", "fletcher");
        profession("librarian", "librarian");
        profession("cartographer", "cartographer");
        profession("cleric", "cleric");
        profession("armor", "armorer");
        profession("weapon", "weaponsmith");
        profession("tool", "toolsmith");
        profession("butcher", "butcher");
        profession("leather", "leatherworker");
        profession("nitwit", "nitwit");

        // Added by this mod, since 1.12.2 has no mason of its own.
        profession("mason", "mason");
    }

    private static final java.util.Set<String> VANILLA_PROFESSIONS =
            new java.util.HashSet<String>(java.util.Arrays.asList(
                    "minecraft:farmer", "minecraft:librarian", "minecraft:priest",
                    "minecraft:smith", "minecraft:butcher", "minecraft:nitwit"));

    private static final Map<String, String> VANILLA_DEFAULTS = new HashMap<String, String>();

    static {
        VANILLA_DEFAULTS.put("minecraft:farmer", "farmer");
        VANILLA_DEFAULTS.put("minecraft:librarian", "librarian");
        VANILLA_DEFAULTS.put("minecraft:priest", "cleric");
        VANILLA_DEFAULTS.put("minecraft:smith", "toolsmith");
        VANILLA_DEFAULTS.put("minecraft:butcher", "butcher");
        VANILLA_DEFAULTS.put("minecraft:nitwit", "nitwit");
    }

    private static final ResourceLocation[] BADGES = {
            badge("stone"), badge("iron"), badge("gold"), badge("emerald"), badge("diamond")
    };

    private VillagerSkin() {
    }

    private static ResourceLocation badge(String name) {
        return new ResourceLocation(ROOT, "textures/entity/villager/level/" + name + ".png");
    }

    @Nullable
    public static ResourceLocation badgeFor(int level) {
        return level >= 1 && level <= BADGES.length ? BADGES[level - 1] : null;
    }

    public static boolean isVanilla(VillagerRegistry.VillagerProfession profession) {
        return profession != null && profession.getRegistryName() != null
                && VANILLA_PROFESSIONS.contains(profession.getRegistryName().toString());
    }

    public static boolean isNitwit(EntityVillager villager) {
        try {
            VillagerRegistry.VillagerProfession profession = villager.getProfessionForge();
            return profession != null && profession.getRegistryName() != null
                    && "minecraft:nitwit".equals(profession.getRegistryName().toString());
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static boolean isVanillaProfession(EntityVillager villager) {
        try {
            return isVanilla(villager.getProfessionForge());
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static String name(@Nullable ResourceLocation location) {
        if (location == null) {
            return "none";
        }
        String path = location.getPath();
        int slash = path.lastIndexOf('/');
        int dot = path.lastIndexOf('.');
        return path.substring(slash + 1, dot < slash ? path.length() : dot);
    }

    public static boolean dressesAsVanilla(EntityVillager villager) {
        try {
            VillagerRegistry.VillagerProfession profession = villager.getProfessionForge();
            if (isVanilla(profession)) {
                return true;
            }
            if (profession == null || !ModOutfits.mentions(profession)) {
                return false;
            }
            int careerId = VillagerLevelCache.career(villager);
            VillagerRegistry.VillagerCareer career = careerId > 0 ? profession.getCareer(careerId - 1) : null;
            return ModOutfits.outfitFor(profession, career) != null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static ResourceLocation outfit(String name) {
        return new ResourceLocation(ROOT, "textures/entity/villager/profession/" + name + ".png");
    }

    private static void profession(String career, String texture) {
        PROFESSIONS.put(career, new ResourceLocation(ROOT, "textures/entity/villager/profession/" + texture + ".png"));
    }

    @Nullable
    public static ResourceLocation professionFor(EntityVillager villager) {
        try {
            VillagerRegistry.VillagerProfession profession = villager.getProfessionForge();
            if (profession == null) {
                return null;
            }

            // Read from what the server sent, not from the entity: careerId is never synced, so on
            // the client the field is always zero and every villager would look unemployed.
            int careerId = VillagerLevelCache.career(villager);
            if (careerId <= 0) {
                return null;
            }

            VillagerRegistry.VillagerCareer career = profession.getCareer(careerId - 1);
            if (career == null) {
                return null;
            }
            String mapped = ModOutfits.outfitFor(profession, career);
            if (mapped != null) {
                return ModOutfits.NONE.equals(mapped) ? null : outfit(mapped);
            }
            if (!isVanilla(profession)) {
                return null;
            }
            ResourceLocation own = PROFESSIONS.get(career.getName());
            if (own != null) {
                return own;
            }
            // A career another mod added to a vanilla profession: that profession's outfit.
            String fallback = VANILLA_DEFAULTS.get(String.valueOf(profession.getRegistryName()));
            return fallback == null ? null : outfit(fallback);
        } catch (RuntimeException e) {
            // getCareer throws on an out-of-range id, which a mod reassigning professions can cause.
            return null;
        }
    }

    public static ResourceLocation typeFor(EntityVillager villager) {
        String type = VillagerLevelCache.type(villager);
        if (type == null) {
            type = com.canoestudio.retrofuturevillageandpillage.data.VillagerTypes.forBiome(
                    villager.world.getBiome(new BlockPos(villager)));
        }
        return type(type);
    }

    private static ResourceLocation type(String name) {
        return new ResourceLocation(ROOT, "textures/entity/villager/type/" + name + ".png");
    }
}
