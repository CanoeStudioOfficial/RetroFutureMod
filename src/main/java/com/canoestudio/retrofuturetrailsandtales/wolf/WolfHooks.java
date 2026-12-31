package com.canoestudio.retrofuturetrailsandtales.wolf;

import com.canoestudio.retrofuturetrailsandtales.armadillo.ArmadilloContent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

/**
 * Hooks for patches P5 ({@code EntityWolf}) and P6 ({@code WorldEntitySpawner}), and 1.20.6's wolf panic goal.
 *
 * <ul>
 *   <li><b>Pack variant</b> (1.20.5's {@code Wolf.finalizeSpawn} and {@code WolfPackData}): the first wolf of a spawned
 *       pack takes its biome's variant and hands it on in the spawn data 1.12.2 passes from one wolf of a pack to the
 *       next ({@code onInitialSpawn}'s {@code IEntityLivingData}); the rest take the same.</li>
 *   <li><b>The {@code variant} tag</b>: 1.20.5 saves a wolf's variant as {@code variant} at the entity's top level, so
 *       {@code /summon minecraft:wolf ~ ~ ~ {variant:"minecraft:ashen"}} and a spawn egg's {@code EntityTag} set it.
 *       Read and written beside this mod's capability.</li>
 *   <li><b>Creature spawn chance</b> at chunk generation ({@code MobSpawnSettings.creatureGenerationProbability}):
 *       1.20.5's badlands 0.03 and wooded badlands 0.04 (1.12.2: 0.1 for every biome).</li>
 * </ul>
 */
public final class WolfHooks {

    /** 1.20.5's {@code Wolf.WolfPackData}. */
    public static final class PackData implements IEntityLivingData {
        /** The pack's variant id: one of the nine, or a data pack's (RetroFutureCore 1.9.0). */
        public final String variant;

        public PackData(String variant) {
            this.variant = variant;
        }
    }

    private WolfHooks() {
    }

    /** P5: {@code EntityWolf.onInitialSpawn}, after the superclass's; @return the spawn data for the pack's next wolf */
    @Nullable
    public static IEntityLivingData initialSpawn(EntityWolf wolf, @Nullable IEntityLivingData data) {
        WolfData d = WolfContent.enabled() ? WolfData.of(wolf) : null;
        if (d == null || wolf.world.isRemote) {
            return data;
        }
        if (data instanceof PackData) {
            d.setVariantId(((PackData) data).variant);
            return data;
        }
        if (d.variant == null) {
            pickSpawnVariant(wolf, d);
        }
        // Spawn data some other mod made is left as it is (vanilla wolves pass none).
        return data == null ? new PackData(d.variantIdOrPale()) : data;
    }

    /**
     * A new wolf's variant: its biome's, or, once a data pack changed or added wolf variants, today's pick over
     * them all (RetroFutureCore 1.9.0's {@code wolf_variant}).
     */
    static void pickSpawnVariant(EntityWolf wolf, WolfData d) {
        BlockPos pos = new BlockPos(wolf);
        com.canoestudio.retrofuturecore.datapack.registry.MobVariants.Kind kind =
                com.canoestudio.retrofuturecore.datapack.registry.MobVariants.Kind.WOLF;
        if (com.canoestudio.retrofuturecore.datapack.registry.MobVariants.packChanged(kind)) {
            String id = com.canoestudio.retrofuturecore.datapack.registry.MobVariants.pick(kind, wolf.world, pos, wolf.world.rand);
            if (id != null && d.setVariantId(id)) {
                return;
            }
        }
        d.variant = WolfVariant.forBiome(wolf.world.getBiome(pos));
        d.packId = null;
    }

    /** Registers the nine with RetroFutureCore's {@code wolf_variant} (1.9.0), by their biome rule. Pre-init. */
    static void registerVariants() {
        for (final WolfVariant v : WolfVariant.values()) {
            java.util.Map<String, ResourceLocation> tex = new java.util.LinkedHashMap<String, ResourceLocation>();
            String ns = v == WolfVariant.PALE ? "minecraft" : com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales.MOD_ID;
            String mod = com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales.MOD_ID;
            String stem = "textures/entity/wolf/" + v.texture;
            tex.put("wild", new ResourceLocation(ns, stem + ".png"));
            tex.put("tame", new ResourceLocation(ns, stem + "_tame.png"));
            tex.put("angry", new ResourceLocation(ns, stem + "_angry.png"));
            tex.put("baby_wild", new ResourceLocation(mod, stem + "_baby.png"));
            tex.put("baby_tame", new ResourceLocation(mod, stem + "_tame_baby.png"));
            tex.put("baby_angry", new ResourceLocation(mod, stem + "_angry_baby.png"));
            java.util.List<com.canoestudio.retrofuturecore.datapack.registry.MobVariants.Spawn> spawns =
                    new java.util.ArrayList<com.canoestudio.retrofuturecore.datapack.registry.MobVariants.Spawn>();
            spawns.add(new com.canoestudio.retrofuturecore.datapack.registry.MobVariants.Spawn(
                    (world, pos) -> world.getBiome(pos).getRegistryName() != null
                            && WolfVariant.forBiomePath(world.getBiome(pos).getRegistryName().getPath()) == v, 1));
            if (v == WolfVariant.PALE) {
                spawns.add(new com.canoestudio.retrofuturecore.datapack.registry.MobVariants.Spawn(null, 0));
            }
            com.canoestudio.retrofuturecore.datapack.registry.MobVariants.register(
                    com.canoestudio.retrofuturecore.datapack.registry.MobVariants.Kind.WOLF, new ResourceLocation(v.id()),
                    tex, "normal", spawns, v);
        }
    }

    /** P5: the first line of {@code EntityWolf.readEntityFromNBT}. */
    public static void readNbt(EntityWolf wolf, NBTTagCompound tag) {
        if (!WolfContent.enabled() || !tag.hasKey("variant", 8)) {
            return;
        }
        WolfData d = WolfData.of(wolf);
        String id = idOfTag(tag.getString("variant"));
        if (d != null && id != null) {
            d.setVariantId(id);
        }
    }

    /** P5: the first line of {@code EntityWolf.writeEntityToNBT}. */
    public static void writeNbt(EntityWolf wolf, NBTTagCompound tag) {
        WolfData d = WolfContent.enabled() ? WolfData.of(wolf) : null;
        String id = d == null ? null : d.missing != null ? d.missing : d.variantId();
        if (id != null) {
            tag.setString("variant", id);
        }
    }

    /** @return the variant of a tag value, with or without its namespace (1.20.5 reads a resource location) */
    @Nullable
    static String idOfTag(String value) {
        try {
            return new ResourceLocation(value).toString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Nullable
    static WolfVariant byTag(String value) {
        try {
            return WolfVariant.byId(new ResourceLocation(value).toString());
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** P6: {@code WorldEntitySpawner.performWorldGenSpawning}'s {@code biome.getSpawningChance()}. */
    public static float spawningChance(Biome biome) {
        float vanilla = biome.getSpawningChance();
        ResourceLocation id = biome.getRegistryName();
        if (id == null) {
            return vanilla;
        }
        String path = id.getPath();
        boolean mc = "minecraft".equals(id.getNamespace());
        if (WolfContent.enabled() && (mc ? path.equals("mesa_rock") || path.equals("mutated_mesa_rock") : path.equals("wooded_badlands"))) {
            return 0.04F;
        }
        if (ArmadilloContent.enabled() && (mc ? path.equals("mesa") || path.equals("mutated_mesa") || path.equals("mesa_clear_rock")
                || path.equals("mutated_mesa_clear_rock") : path.equals("badlands") || path.equals("eroded_badlands"))) {
            return 0.03F;
        }
        return vanilla;
    }

    /** 1.20.6's {@code Wolf.WolfPanicGoal}: a wolf runs only when on fire or freezing (not when hurt, as other animals). */
    public static final class Panic extends EntityAIPanic {
        public Panic(EntityCreature wolf) {
            super(wolf, 1.5D);
        }

        @Override
        public boolean shouldExecute() {
            if (!this.creature.isBurning() && !freezing(this.creature)) {
                return false;
            }
            if (this.creature.isBurning()) {
                // 1.12.2's own: water within 5 when burning, else a random spot.
                return super.shouldExecute();
            }
            return findRandomPosition();
        }
    }

    private static Method inSnow;
    private static boolean noFreezing;

    /** 1.20.6's {@code isFreezing}: in powder snow, which is Caves &amp; Cliffs' ({@code powdersnow.Freezing.inSnow}). */
    static boolean freezing(Entity entity) {
        if (noFreezing) {
            return false;
        }
        try {
            if (inSnow == null) {
                inSnow = Class.forName("com.canoestudio.retrofuturelushcave.powdersnow.Freezing").getMethod("inSnow", Entity.class);
            }
            return Boolean.TRUE.equals(inSnow.invoke(null, entity));
        } catch (ReflectiveOperationException | RuntimeException e) {
            noFreezing = true;
            return false;
        }
    }
}
