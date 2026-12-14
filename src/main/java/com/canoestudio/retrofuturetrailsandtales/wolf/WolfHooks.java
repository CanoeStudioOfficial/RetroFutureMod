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

public final class WolfHooks {

    public static final class PackData implements IEntityLivingData {
        public final WolfVariant variant;

        public PackData(WolfVariant variant) {
            this.variant = variant;
        }
    }

    private WolfHooks() {
    }

    @Nullable
    public static IEntityLivingData initialSpawn(EntityWolf wolf, @Nullable IEntityLivingData data) {
        WolfData d = WolfContent.enabled() ? WolfData.of(wolf) : null;
        if (d == null || wolf.world.isRemote) {
            return data;
        }
        if (data instanceof PackData) {
            d.variant = ((PackData) data).variant;
            return data;
        }
        if (d.variant == null) {
            d.variant = WolfVariant.forBiome(wolf.world.getBiome(new BlockPos(wolf)));
        }
        // Spawn data some other mod made is left as it is (vanilla wolves pass none).
        return data == null ? new PackData(d.variant) : data;
    }

    public static void readNbt(EntityWolf wolf, NBTTagCompound tag) {
        if (!WolfContent.enabled() || !tag.hasKey("variant", 8)) {
            return;
        }
        WolfData d = WolfData.of(wolf);
        WolfVariant v = byTag(tag.getString("variant"));
        if (d != null && v != null) {
            d.variant = v;
        }
    }

    public static void writeNbt(EntityWolf wolf, NBTTagCompound tag) {
        WolfData d = WolfContent.enabled() ? WolfData.of(wolf) : null;
        if (d != null && d.variant != null) {
            tag.setString("variant", d.variant.id());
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

    static boolean freezing(Entity entity) {
        if (noFreezing) {
            return false;
        }
        try {
            if (inSnow == null) {
                inSnow = Class.forName("com.canoestudio.cavesandcliffsbackport.powdersnow.Freezing").getMethod("inSnow", Entity.class);
            }
            return Boolean.TRUE.equals(inSnow.invoke(null, entity));
        } catch (ReflectiveOperationException | RuntimeException e) {
            noFreezing = true;
            return false;
        }
    }
}
