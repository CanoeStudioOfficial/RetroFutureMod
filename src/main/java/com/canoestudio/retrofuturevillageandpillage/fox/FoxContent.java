package com.canoestudio.retrofuturevillageandpillage.fox;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.compat.FutureMc;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class FoxContent {

    private static final int FOX_ID = 108;

    private static final int EGG_BASE = 14005919;
    private static final int EGG_SPOTS = 13396256;

    @Nullable
    public static BlockSweetBerryBush bush;
    @Nullable
    public static ItemSweetBerries sweetBerries;

    private static final Map<String, SoundEvent> SOUNDS = new HashMap<String, SoundEvent>();

    private static final Map<Biome, Boolean> FOX_BIOMES = new HashMap<Biome, Boolean>();

    private FoxContent() {
    }

    public static boolean registered() {
        return ModConfig.foxes.enabled;
    }

    public static boolean live() {
        return registered() && !(ModConfig.compat.futureMcDuplicates == FutureMc.Duplicates.KEEP_FUTURE_MC
                && futureMcBerries() != null);
    }

    @Nullable
    public static Item futureMcBerries() {
        return item(FutureMc.MOD_ID, "sweet_berries");
    }

    @Nullable
    public static Item berries() {
        if (live()) {
            return sweetBerries;
        }
        Item theirs = futureMcBerries();
        return theirs != null ? theirs : sweetBerries;
    }

    @Nullable
    public static Block berryBush() {
        if (live()) {
            return bush;
        }
        Block theirs = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(FutureMc.MOD_ID, "sweet_berry_bush"));
        return theirs != null && theirs != Blocks.AIR ? theirs : bush;
    }

    public static boolean isBerries(net.minecraft.item.ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        if (item == sweetBerries || (item != null && item == futureMcBerries())) {
            return true;
        }
        for (int id : OreDictionary.getOreIDs(stack)) {
            if ("cropSweetberry".equals(OreDictionary.getOreName(id))) {
                return true;
            }
        }
        return false;
    }

    public static Set<Item> hiddenItems() {
        Item theirs = futureMcBerries();
        if (!registered() || theirs == null) {
            return Collections.emptySet();
        }
        switch (ModConfig.compat.futureMcDuplicates) {
            case KEEP_OURS:
                return Collections.singleton(theirs);
            case KEEP_FUTURE_MC:
                return Collections.<Item>singleton(sweetBerries);
            default:
                return Collections.emptySet();
        }
    }

    public static SoundEvent sound(String name) {
        SoundEvent sound = SOUNDS.get(name);
        if (sound == null) {
            throw new IllegalStateException("No fox sound '" + name + "'");
        }
        return sound;
    }

    // ------------------------------------------------------------------------------- registration

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (!registered()) {
            return;
        }
        String[][] sounds = {
                {"ambient", "entity.fox.ambient"}, {"hurt", "entity.fox.hurt"}, {"death", "entity.fox.death"},
                {"aggro", "entity.fox.aggro"}, {"sniff", "entity.fox.sniff"}, {"bite", "entity.fox.bite"},
                {"eat", "entity.fox.eat"}, {"screech", "entity.fox.screech"}, {"sleep", "entity.fox.sleep"},
                {"spit", "entity.fox.spit"}, {"bushBreak", "block.sweet_berry_bush.break"},
                {"bushPlace", "block.sweet_berry_bush.place"}, {"thorns", "entity.player.hurt_sweet_berry_bush"},
                {"pick", "item.sweet_berries.pick_from_bush"},
        };
        for (String[] sound : sounds) {
            // The bush's two were made early (see ensureSounds); register those same objects.
            SoundEvent made = SOUNDS.get(sound[0]);
            if (made == null) {
                made = early(sound[1]);
                SOUNDS.put(sound[0], made);
            }
            event.getRegistry().register(made);
        }
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        if (!registered()) {
            return;
        }
        // Sound events come later than blocks, so the bush's sound type is filled in from names now
        // and swapped for the registered events below.
        ensureSounds();
        bush = new BlockSweetBerryBush();
        bush.setRegistryName(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "sweet_berry_bush"));
        bush.setTranslationKey(RetroFutureVillageAndPillage.MOD_ID + ".sweet_berry_bush");
        event.getRegistry().register(bush);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (!registered()) {
            return;
        }
        sweetBerries = new ItemSweetBerries();
        sweetBerries.setRegistryName(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "sweet_berries"));
        sweetBerries.setTranslationKey(RetroFutureVillageAndPillage.MOD_ID + ".sweet_berries");
        CreativePlacement.place(sweetBerries);
        event.getRegistry().register(sweetBerries);
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!registered()) {
            return;
        }
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityFox.class)
                .id(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "fox"), FOX_ID)
                .name(RetroFutureVillageAndPillage.MOD_ID + ".fox").egg(EGG_BASE, EGG_SPOTS).tracker(80, 3, true).build());
    }

    private static void ensureSounds() {
        if (!SOUNDS.isEmpty()) {
            return;
        }
        SOUNDS.put("bushBreak", early("block.sweet_berry_bush.break"));
        SOUNDS.put("bushPlace", early("block.sweet_berry_bush.place"));
    }

    private static SoundEvent early(String path) {
        ResourceLocation name = new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, path);
        return new SoundEvent(name).setRegistryName(name);
    }

    // ---------------------------------------------------------------------------------- lifecycle

    public static void init() {
        if (!registered()) {
            return;
        }
        OreDictionary.registerOre("cropSweetberry", sweetBerries);
        OreDictionary.registerOre("listAllberry", sweetBerries);
        com.canoestudio.retrofuturevillageandpillage.block.Compostables.register(0.3F, sweetBerries);
        Item theirs = futureMcBerries();
        if (theirs != null) {
            com.canoestudio.retrofuturevillageandpillage.block.Compostables.register(0.3F, theirs);
        }

        for (Item hidden : hiddenItems()) {
            hidden.setCreativeTab(null);
        }

        if (!live()) {
            RetroFutureVillageAndPillage.LOGGER.info("Future MC's sweet berries are kept; this mod's bushes and foxes stay "
                    + "registered but do not generate or spawn (compat.futureMcDuplicates).");
            return;
        }
        GameRegistry.registerWorldGenerator(new BerryBushGenerator(), 10);
        addSpawns();
    }

    private static void addSpawns() {
        Set<String> extra = new HashSet<String>(Arrays.asList(ModConfig.foxes.extraFoxBiomes));
        Set<String> blacklist = new HashSet<String>(Arrays.asList(ModConfig.foxes.foxBiomeBlacklist));
        List<Biome> red = new ArrayList<Biome>();
        List<Biome> snow = new ArrayList<Biome>();

        for (Biome biome : ForgeRegistries.BIOMES) {
            String name = String.valueOf(biome.getRegistryName());
            if (blacklist.contains(name)) {
                continue;
            }
            if (extra.contains(name) || BiomeDictionary.hasType(biome, BiomeDictionary.Type.CONIFEROUS)) {
                boolean snowy = isSnowy(biome);
                FOX_BIOMES.put(biome, snowy);
                (snowy ? snow : red).add(biome);
            }
        }

        int min = ModConfig.foxes.minGroup;
        int max = Math.max(min, ModConfig.foxes.maxGroup);
        if (ModConfig.foxes.spawnWeight > 0 && !FOX_BIOMES.isEmpty()) {
            Set<Biome> all = new LinkedHashSet<Biome>(red);
            all.addAll(snow);
            EntityRegistry.addSpawn(EntityFox.class, ModConfig.foxes.spawnWeight, min, max, EnumCreatureType.CREATURE,
                    all.toArray(new Biome[0]));
        }
        RetroFutureVillageAndPillage.LOGGER.info("Foxes spawn in {} biomes ({} with snow foxes).", FOX_BIOMES.size(), snow.size());
    }

    public static boolean isSnowy(Biome biome) {
        return biome.isSnowyBiome() || BiomeDictionary.hasType(biome, BiomeDictionary.Type.SNOWY);
    }

    static void removeDuplicateSpawns() {
        if (!live() || ModConfig.compat.futureMcDuplicates != FutureMc.Duplicates.KEEP_OURS) {
            return;
        }
        EntityEntry theirs = ForgeRegistries.ENTITIES.getValue(new ResourceLocation(FutureMc.MOD_ID, "fox"));
        if (theirs == null || theirs.getEntityClass() == null) {
            return;
        }
        @SuppressWarnings("unchecked")
        Class<? extends net.minecraft.entity.EntityLiving> type =
                (Class<? extends net.minecraft.entity.EntityLiving>) theirs.getEntityClass();
        EntityRegistry.removeSpawn(type, EnumCreatureType.CREATURE,
                ForgeRegistries.BIOMES.getValuesCollection().toArray(new Biome[0]));
        RetroFutureVillageAndPillage.LOGGER.info("Future MC's fox no longer spawns naturally; this mod's is kept "
                + "(compat.futureMcDuplicates).");
    }

    @Nullable
    private static Item item(String mod, String path) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(mod, path));
        return item == null || item == net.minecraft.init.Items.AIR ? null : item;
    }
}
