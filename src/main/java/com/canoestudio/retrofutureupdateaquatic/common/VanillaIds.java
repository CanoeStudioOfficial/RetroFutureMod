package com.canoestudio.retrofutureupdateaquatic.common;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.datafix.FixTypes;
import net.minecraft.util.datafix.IFixableData;
import net.minecraftforge.common.util.ModFixs;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;

import java.util.Arrays;
import java.util.List;

/**
 * This mod's effects and potion types go by current Java's ids ({@code minecraft:slow_falling}), not this mod's own.
 * A world saved with the old {@code retrofutureupdateaquatic:<name>} ids keeps them: each is remapped onto {@code minecraft:<name>}
 * as the world loads (numeric ids, so active effects carry over). Forge keeps no alias after that first load:
 * potion items, which name their type by string, are rewritten by {@link #registerFixes} where there are any.
 */
@Mod.EventBusSubscriber(modid = "retrofutureupdateaquatic")
public final class VanillaIds {

    /** The effects that moved to {@code minecraft:}. */
    static final List<String> EFFECTS = Arrays.asList("conduit_power", "dolphins_grace", "slow_falling");
    /** The potion types that moved to {@code minecraft:}. */
    static final List<String> POTIONS = Arrays.asList("slow_falling", "long_slow_falling", "turtle_master", "long_turtle_master", "strong_turtle_master");

    private VanillaIds() {
    }

    /** This mod's data version for Forge's fixer: 1 = potion items name the moved types by {@code minecraft:}. */
    static final int DATA_VERSION = 1;

    /**
     * Pre-init. Items and entities name their potion type by string ({@code "Potion":"<id>"}), which no remap reaches
     * after the first load, so the fixer rewrites this mod's moved names as each chunk and player loads: potions,
     * splash and lingering potions and tipped arrows in any inventory, and tipped arrows and effect clouds in the world.
     */
    public static void registerFixes() {
        ModFixs fixes = FMLCommonHandler.instance().getDataFixer().init("retrofutureupdateaquatic", DATA_VERSION);
        fixes.registerFix(FixTypes.ITEM_INSTANCE, new IFixableData() {
            @Override
            public int getFixVersion() {
                return DATA_VERSION;
            }

            @Override
            public NBTTagCompound fixTagCompound(NBTTagCompound compound) {
                if (compound.hasKey("tag", 10)) {
                    fixPotion(compound.getCompoundTag("tag"));
                }
                return compound;
            }
        });
        fixes.registerFix(FixTypes.ENTITY, new IFixableData() {
            @Override
            public int getFixVersion() {
                return DATA_VERSION;
            }

            @Override
            public NBTTagCompound fixTagCompound(NBTTagCompound compound) {
                fixPotion(compound);
                return compound;
            }
        });
    }

    /** {@code "Potion":"retrofutureupdateaquatic:<moved name>"} becomes {@code "minecraft:<moved name>"}. */
    static void fixPotion(NBTTagCompound tag) {
        if (!tag.hasKey("Potion", 8)) {
            return;
        }
        String name = tag.getString("Potion");
        int colon = name.indexOf(':');
        if (colon > 0 && "retrofutureupdateaquatic".equals(name.substring(0, colon)) && POTIONS.contains(name.substring(colon + 1))) {
            tag.setString("Potion", "minecraft:" + name.substring(colon + 1));
        }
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
        if (!"retrofutureupdateaquatic".equals(missing.getNamespace()) || !names.contains(missing.getPath())) {
            return null;
        }
        ResourceLocation id = id(missing.getPath());
        T value = registry.getValue(id);
        return value != null && id.equals(value.getRegistryName()) ? value : null;
    }
}
