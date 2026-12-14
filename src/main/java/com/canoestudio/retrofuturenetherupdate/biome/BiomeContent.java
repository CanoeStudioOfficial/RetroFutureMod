package com.canoestudio.retrofuturenetherupdate.biome;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.common.Content;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Biomes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DimensionType;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldProviderHell;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.EnumMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = RetroFutureNetherUpdate.MOD_ID)
public final class BiomeContent {

    private static volatile boolean providerReplaced;

    private BiomeContent() {
    }

    public static boolean enabled() {
        return ModConfig.biomes.enabled;
    }

    public static boolean providerReplaced() {
        return providerReplaced;
    }

    @SubscribeEvent
    public static void registerBiomes(RegistryEvent.Register<Biome> event) {
        if (!enabled()) {
            return;
        }
        for (NetherBiomes.Kind kind : NetherBiomes.Kind.values()) {
            if (kind == NetherBiomes.Kind.NETHER_WASTES) {
                continue;
            }
            // The English name until post-init puts the language file's in (1.12.2 biome names are plain text).
            NetherBiome biome = new NetherBiome(kind, kind.id);
            biome.setRegistryName(Content.id(kind.id));
            event.getRegistry().register(biome);
            BiomeDictionary.addTypes(biome, BiomeDictionary.Type.NETHER, BiomeDictionary.Type.HOT, BiomeDictionary.Type.DRY);
            NetherBiomes.put(kind, biome);
        }
    }

    public static void postInit() {
        if (!enabled()) {
            return;
        }
        MinecraftForge.EVENT_BUS.register(NetherSurfaces.class);
        MinecraftForge.TERRAIN_GEN_BUS.register(new TerrainEvents());
        MinecraftForge.EVENT_BUS.register(new WastesEvents());
        names(new java.util.function.Function<String, String>() {
            @Override
            @SuppressWarnings("deprecation")
            public String apply(String key) {
                return net.minecraft.util.text.translation.I18n.canTranslate(key)
                        ? net.minecraft.util.text.translation.I18n.translateToLocal(key) : null;
            }
        });
        spawns();
        replaceProvider();
        NetherApiCompat.postInit();
    }

    // ------------------------------------------------------------------------------------------
    // Names
    // ------------------------------------------------------------------------------------------

    private static Field nameField;

    public static String nameKey(NetherBiomes.Kind kind) {
        return "biome." + RetroFutureNetherUpdate.MOD_ID + "." + kind.id;
    }

    public static void names(java.util.function.Function<String, String> translate) {
        if (!enabled()) {
            return;
        }
        try {
            if (nameField == null) {
                nameField = ReflectionHelper.findField(Biome.class, "biomeName", "field_76791_y");
            }
            for (NetherBiomes.Kind kind : NetherBiomes.Kind.values()) {
                Biome biome = NetherBiomes.biome(kind);
                String name = translate.apply(nameKey(kind));
                if (biome != null && name != null) {
                    nameField.set(biome, name);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureNetherUpdate.LOGGER.warn("Could not name the nether biomes", e);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Spawns: 1.16.5's BiomeMaker
    // ------------------------------------------------------------------------------------------

    private static void spawns() {
        Biome crimson = NetherBiomes.biome(NetherBiomes.Kind.CRIMSON_FOREST);
        add(crimson, "hoglin", EnumCreatureType.MONSTER, 9, 3, 4);
        // Piglins follow their stream's own switch (piglins.spawn); add() skips one already registered.
        if (ModConfig.piglins.spawn) {
            add(crimson, "piglin", EnumCreatureType.MONSTER, 5, 3, 4);
            add(Biomes.HELL, "piglin", EnumCreatureType.MONSTER, 15, 4, 4);
        }
        // Striders (stream R) already spawn in nether wastes; 1.16 has them in all five.
        if (ModConfig.striders.spawn) {
            for (NetherBiomes.Kind kind : NetherBiomes.Kind.values()) {
                if (kind != NetherBiomes.Kind.NETHER_WASTES) {
                    add(NetherBiomes.biome(kind), "strider", EnumCreatureType.CREATURE, 60, 1, 2);
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void add(@Nullable Biome biome, String name, EnumCreatureType type, int weight, int min, int max) {
        EntityEntry entry = ForgeRegistries.ENTITIES.getValue(new ResourceLocation(RetroFutureNetherUpdate.MOD_ID, name));
        if (biome == null || entry == null || !EntityLiving.class.isAssignableFrom(entry.getEntityClass())) {
            return;
        }
        Class<? extends EntityLiving> cls = (Class<? extends EntityLiving>) entry.getEntityClass();
        for (Biome.SpawnListEntry e : biome.getSpawnableList(type)) {
            if (e.entityClass == cls) {
                return;
            }
        }
        biome.getSpawnableList(type).add(new Biome.SpawnListEntry(cls, weight, min, max));
    }

    @Nullable
    static Class<? extends Entity> entity(String name) {
        EntityEntry entry = ForgeRegistries.ENTITIES.getValue(new ResourceLocation(RetroFutureNetherUpdate.MOD_ID, name));
        return entry == null ? null : entry.getEntityClass();
    }

    // ------------------------------------------------------------------------------------------
    // The provider
    // ------------------------------------------------------------------------------------------

    public static boolean netherIsVanilla(DimensionType type) {
        if (type == DimensionType.NETHER) {
            return true;
        }
        try {
            WorldProvider p = type.createDimension();
            return p.getClass() == WorldProviderHell.class;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static void replaceProvider() {
        if (!DimensionManager.isDimensionRegistered(-1)) {
            RetroFutureNetherUpdate.LOGGER.info("No nether dimension is registered; the 1.16 nether biomes are not used.");
            return;
        }
        DimensionType current = DimensionManager.getProviderType(-1);
        DimensionType theirs = null;
        if (!netherIsVanilla(current)) {
            theirs = current;
            // Its regions are made either way; a world whose mode is BOTH uses them (NetherMode).
            OtherNethers.collect();
            RetroFutureNetherUpdate.LOGGER.info("Another mod has replaced the nether ({}). Each world keeps its own choice of whose "
                    + "nether biomes it gets; new worlds take biomes.otherMods ({}).", providerName(current), ModConfig.biomes.otherMods);
        }
        DimensionType ours = DimensionType.register("the_nether", "_nether", -1, WorldProviderNether.class, false);
        MinecraftForge.EVENT_BUS.register(NetherMode.class);
        NetherMode.init(ours, theirs);
        RetroFutureNetherUpdate.LOGGER.info("The nether uses 1.16's biomes{}.", theirs == null ? "" : " (in a world whose mode is BOTH or OURS)");
    }

    static void setProviderReplaced(boolean replaced) {
        providerReplaced = replaced;
    }

    private static String providerName(DimensionType type) {
        try {
            return type + ", " + type.createDimension().getClass().getName();
        } catch (RuntimeException e) {
            return String.valueOf(type);
        }
    }

    public static Map<NetherBiomes.Kind, Float> weights() {
        Map<NetherBiomes.Kind, Float> out = new EnumMap<NetherBiomes.Kind, Float>(NetherBiomes.Kind.class);
        for (NetherBiomes.Kind kind : NetherBiomes.Kind.values()) {
            RetroFutureNetherUpdate.BIOME_WEIGHTS.get(kind.id); // logs an unreadable line, once per list
            String text = RetroFutureNetherUpdate.BIOME_WEIGHTS.text(kind.id);
            if (text == null) {
                continue;
            }
            try {
                float w = Float.parseFloat(text);
                if (w >= 0.0F && !Float.isNaN(w) && !Float.isInfinite(w)) {
                    out.put(kind, w);
                }
            } catch (NumberFormatException ignored) {
                RetroFutureNetherUpdate.LOGGER.warn("biomes.weights: '{}' is not a number", text);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------
    // 1.12.2's nether decoration, per biome
    // ------------------------------------------------------------------------------------------

    @Nullable
    public static NetherBiomes.Kind decorationKind(net.minecraft.world.World world, int chunkX, int chunkZ) {
        Biome biome = world.getBiome(new BlockPos((chunkX << 4) + 16, 0, (chunkZ << 4) + 16));
        NetherBiomes.Kind kind = NetherBiomes.of(biome);
        if (kind != null || NetherApiCompat.hosts(world)) {
            return kind; // Nether API's nether: other mods' biomes are its own, and only vanilla's hell is the wastes
        }
        return OtherNethers.isForeign(biome) ? null : NetherBiomes.Kind.NETHER_WASTES;
    }

    public static final class TerrainEvents {
        @SubscribeEvent
        public void populate(PopulateChunkEvent.Populate event) {
            if (event.getType() == PopulateChunkEvent.Populate.EventType.NETHER_LAVA && NetherBiomes.decorates(event.getWorld())
                    && decorationKind(event.getWorld(), event.getChunkX(), event.getChunkZ()) == NetherBiomes.Kind.BASALT_DELTAS) {
                event.setResult(Event.Result.DENY);
            }
        }

        @SubscribeEvent
        public void decorate(DecorateBiomeEvent.Decorate event) {
            if (event.getType() != DecorateBiomeEvent.Decorate.EventType.SHROOM || !NetherBiomes.decorates(event.getWorld())) {
                return;
            }
            NetherBiomes.Kind kind = decorationKind(event.getWorld(), event.getChunkPos().x, event.getChunkPos().z);
            if (kind == NetherBiomes.Kind.CRIMSON_FOREST || kind == NetherBiomes.Kind.WARPED_FOREST || kind == NetherBiomes.Kind.SOUL_SAND_VALLEY) {
                event.setResult(Event.Result.DENY);
            }
        }
    }

    public static final class WastesEvents {
        @SubscribeEvent
        public void decorated(DecorateBiomeEvent.Post event) {
            if (!NetherBiomes.decorates(event.getWorld())) {
                return;
            }
            int cx = event.getChunkPos().x;
            int cz = event.getChunkPos().z;
            if (decorationKind(event.getWorld(), cx, cz) == NetherBiomes.Kind.NETHER_WASTES
                    && !(event.getWorld().getBiome(new BlockPos((cx << 4) + 16, 0, (cz << 4) + 16)) instanceof NetherBiome)) {
                NetherDecorator.decorate(NetherBiomes.Kind.NETHER_WASTES, event.getWorld(), event.getRand(), cx, cz);
            }
        }
    }
}
