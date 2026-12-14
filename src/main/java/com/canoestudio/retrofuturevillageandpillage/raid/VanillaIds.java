package com.canoestudio.retrofuturevillageandpillage.raid;

import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionType;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;

import java.util.Arrays;
import java.util.List;

/**
 * This mod's effects and potion types go by current Java's ids ({@code minecraft:bad_omen}), not this mod's own.
 * A world saved with the old {@code retrofuturevillageandpillage:<name>} ids keeps them: each is remapped onto {@code minecraft:<name>}
 * as the world loads (numeric ids, so active effects carry over). Forge keeps no alias after that first load:
 * this mod has no potion types, so nothing else names them.
 */
@Mod.EventBusSubscriber(modid = "retrofuturevillageandpillage")
public final class VanillaIds {

    /** The effects that moved to {@code minecraft:}. */
    static final List<String> EFFECTS = Arrays.asList("bad_omen", "raid_omen", "hero_of_the_village");
    /** The potion types that moved to {@code minecraft:}. */
    static final List<String> POTIONS = Arrays.asList();

    private VanillaIds() {
    }

    /** @return {@code minecraft:<name>} */
    public static ResourceLocation id(String name) {
        return new ResourceLocation("minecraft", name);
    }

    @SubscribeEvent
    public static void remapEffects(RegistryEvent.MissingMappings<Potion> event) {
        for (RegistryEvent.MissingMappings.Mapping<Potion> m : event.getAllMappings()) {
            Potion p = target(ForgeRegistries.POTIONS, m.key, EFFECTS);
            if (p != null) {
                m.remap(p);
            }
        }
    }

    @SubscribeEvent
    public static void remapPotions(RegistryEvent.MissingMappings<PotionType> event) {
        for (RegistryEvent.MissingMappings.Mapping<PotionType> m : event.getAllMappings()) {
            PotionType p = target(ForgeRegistries.POTION_TYPES, m.key, POTIONS);
            if (p != null) {
                m.remap(p);
            }
        }
    }

    private static <T extends IForgeRegistryEntry<T>> T target(IForgeRegistry<T> registry, ResourceLocation missing, List<String> names) {
        if (!"retrofuturevillageandpillage".equals(missing.getNamespace()) || !names.contains(missing.getPath())) {
            return null;
        }
        ResourceLocation id = id(missing.getPath());
        T value = registry.getValue(id);
        return value != null && id.equals(value.getRegistryName()) ? value : null;
    }
}
