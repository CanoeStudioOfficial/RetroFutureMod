package com.canoestudio.retrofuturetrickytrials.animals;

import com.canoestudio.retrofuturecore.datapack.registry.MobVariants;
import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.network.NetworkHandler;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants;

import javax.annotation.Nullable;
import java.util.Random;

/** The variants' rules: which animals have one, picking by biome, saving, breeding, syncing, sheep colors. */
public final class FarmAnimals {

    public enum Kind { COW, PIG, CHICKEN }

    private FarmAnimals() {
    }

    /** @return true for the entities that carry {@link AnimalData}: cows (not mooshrooms), pigs, chickens, wolves */
    static boolean carries(Entity e) {
        return (e instanceof EntityCow && !(e instanceof EntityMooshroom)) || e instanceof EntityPig
                || e instanceof EntityChicken || e instanceof EntityWolf;
    }

    /** @return the kind of farm animal, whatever its switch says, or null */
    @Nullable
    public static Kind kindOf(Entity e) {
        if (e instanceof EntityMooshroom) {
            return null;
        }
        if (e instanceof EntityCow) {
            return Kind.COW;
        }
        if (e instanceof EntityPig) {
            return Kind.PIG;
        }
        if (e instanceof EntityChicken) {
            return Kind.CHICKEN;
        }
        return null;
    }

    /** @return whether this kind's variants are switched on */
    public static boolean on(Kind kind) {
        if (!ModConfig.animals.enabled) {
            return false;
        }
        switch (kind) {
            case COW:
                return ModConfig.animals.cowVariants;
            case PIG:
                return ModConfig.animals.pigVariants;
            default:
                return ModConfig.animals.chickenVariants;
        }
    }

    /** @return the variant, or for a data pack's variant the one whose model it is drawn on */
    public static FarmVariant variant(Entity e) {
        AnimalData d = AnimalData.of(e);
        return d == null ? FarmVariant.TEMPERATE : d.variant;
    }

    /** @return the variant's id: {@code minecraft:cold}, or a data pack's (RetroFutureCore 1.9.0) */
    public static String variantId(Entity e) {
        AnimalData d = AnimalData.of(e);
        return d == null ? FarmVariant.TEMPERATE.id.toString() : d.packId != null ? d.packId : d.variant.id.toString();
    }

    /** @return true when the animal is one of a data pack's new variants */
    public static boolean packVariant(Entity e) {
        AnimalData d = AnimalData.of(e);
        return d != null && d.packId != null;
    }

    /** Sets an animal's variant; on a server, every player tracking it is told. */
    public static void setVariant(Entity e, FarmVariant v) {
        AnimalData d = AnimalData.of(e);
        if (d == null || v == null) {
            return;
        }
        d.variant = v;
        d.packId = null;
        d.missing = null;
        tell(e, v.id.toString());
    }

    /**
     * Sets an animal's variant by id: ours, or a data pack's new one (drawn on the model its {@code model} names).
     * An id neither knows changes nothing.
     */
    public static void setVariantId(Entity e, String id) {
        AnimalData d = AnimalData.of(e);
        Kind kind = kindOf(e);
        if (d == null || kind == null) {
            return;
        }
        FarmVariant own = FarmVariant.byId(id);
        if (own != null) {
            setVariant(e, own);
            return;
        }
        MobVariants.Variant v = MobVariants.get(coreKind(kind), id);
        if (v == null) {
            return;
        }
        d.variant = v.owner instanceof FarmVariant ? (FarmVariant) v.owner
                : "cold".equals(v.model) ? FarmVariant.COLD : "warm".equals(v.model) ? FarmVariant.WARM : FarmVariant.TEMPERATE;
        d.packId = v.owner instanceof FarmVariant ? null : MobVariants.idOf(v);
        d.missing = null;
        tell(e, variantId(e));
    }

    private static void tell(Entity e, String id) {
        if (e.world instanceof WorldServer) {
            WorldServer world = (WorldServer) e.world;
            if (!world.getMinecraftServer().isCallingFromMinecraftThread()) {
                // Population on another thread (Multi-Core's worldgen thread): FML's packet channel is not thread-safe,
                // so the server thread sends it next tick, with the variant the animal has by then. A player who starts
                // tracking it meanwhile gets it from AnimalsContent.startTracking.
                world.addScheduledTask(() -> tell(e, variantId(e)));
                return;
            }
            // Through the channel, which gives each player a copy: one FMLProxyPacket sent to two players disconnects
            // the second (its buffer is released by the first).
            NetworkHandler.channel.sendToAllTracking(new AnimalVariantMessage(e.getEntityId(), id), e);
        }
    }

    /** @return RetroFutureCore's variant registry kind for a farm animal kind */
    public static MobVariants.Kind coreKind(Kind kind) {
        switch (kind) {
            case COW:
                return MobVariants.Kind.COW;
            case PIG:
                return MobVariants.Kind.PIG;
            default:
                return MobVariants.Kind.CHICKEN;
        }
    }

    /**
     * Registers the three variants of each kind with RetroFutureCore's {@code cow_variant}, {@code pig_variant} and
     * {@code chicken_variant} (1.9.0), with this mod's biome rule as their spawn conditions, so data packs can change
     * them and add their own. Call in pre-init.
     */
    static void registerVariants() {
        for (Kind kind : Kind.values()) {
            String mob = kind.name().toLowerCase(java.util.Locale.ROOT);
            for (final FarmVariant v : FarmVariant.values()) {
                java.util.Map<String, net.minecraft.util.ResourceLocation> tex = new java.util.LinkedHashMap<String, net.minecraft.util.ResourceLocation>();
                tex.put("adult", new net.minecraft.util.ResourceLocation(com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials.MOD_ID,
                        "textures/entity/" + mob + "/" + v.name + "_" + mob + ".png"));
                MobVariants.Spawn spawn = v == FarmVariant.TEMPERATE ? new MobVariants.Spawn(null, 0)
                        : new MobVariants.Spawn((world, pos) -> FarmVariant.forBiome(world.getBiome(pos)) == v, 1);
                MobVariants.register(coreKind(kind), v.id, tex, v == FarmVariant.TEMPERATE ? "normal" : v.name,
                        java.util.Collections.singletonList(spawn), v);
            }
        }
    }

    public static WolfVoice voice(Entity e) {
        AnimalData d = AnimalData.of(e);
        return d == null ? WolfVoice.CLASSIC : d.voice;
    }

    public static void setVoice(Entity e, WolfVoice v) {
        AnimalData d = AnimalData.of(e);
        if (d != null && v != null) {
            d.voice = v;
        }
    }

    /** 1.21.5's {@code finalizeSpawn}: the variant of the biome at the animal's block, and a wolf's random voice. */
    static void initialSpawn(Entity e) {
        if (e.world == null || e.world.isRemote || !ModConfig.animals.enabled) {
            return;
        }
        Kind kind = kindOf(e);
        if (kind != null && on(kind)) {
            BlockPos pos = new BlockPos(e);
            if (MobVariants.packChanged(coreKind(kind))) {
                // A data pack changed or added variants: today's pick over all of them (RetroFutureCore 1.9.0).
                String id = MobVariants.pick(coreKind(kind), e.world, pos, e.world.rand);
                if (id != null) {
                    setVariantId(e, id);
                }
            } else {
                setVariant(e, FarmVariant.forBiome(e.world.getBiome(pos)));
            }
        }
        if (e instanceof EntityWolf && ModConfig.animals.wolfSoundVariants) {
            setVoice(e, WolfVoice.random(e.world.rand));
        }
    }

    /** Vanilla's {@code VariantUtils.readVariant} and the wolf's {@code sound_variant}: an unknown id changes nothing. */
    static void read(Entity e, NBTTagCompound tag) {
        AnimalData d = AnimalData.of(e);
        if (d == null) {
            return;
        }
        if (kindOf(e) != null && tag.hasKey("variant", Constants.NBT.TAG_STRING)) {
            String saved = tag.getString("variant");
            setVariantId(e, saved);
            d.missing = saved.equals(variantId(e)) || saved.indexOf(':') < 0 ? null : saved;
        }
        if (e instanceof EntityWolf && tag.hasKey("sound_variant", Constants.NBT.TAG_STRING)) {
            WolfVoice v = WolfVoice.byId(tag.getString("sound_variant"));
            if (v != null) {
                d.voice = v;
            }
        }
    }

    static void write(Entity e, NBTTagCompound tag) {
        AnimalData d = AnimalData.of(e);
        if (d == null) {
            return;
        }
        if (kindOf(e) != null) {
            tag.setString("variant", d.missing != null ? d.missing : variantId(e));
        }
        if (e instanceof EntityWolf) {
            tag.setString("sound_variant", d.voice.id.toString());
        }
    }

    /** 1.21.5's {@code getBreedOffspring}: the baby takes either parent's variant, evenly; a puppy gets a random voice. */
    static void bred(Entity a, Entity b, Entity child, Random rand) {
        Kind kind = kindOf(child);
        if (kind != null && on(kind) && kindOf(a) == kind && kindOf(b) == kind) {
            setVariantId(child, rand.nextBoolean() ? variantId(a) : variantId(b));
        }
        if (child instanceof EntityWolf && ModConfig.animals.wolfSoundVariants) {
            setVoice(child, WolfVoice.random(rand));
        }
    }

    /** 1.21.5's {@code SheepColorSpawnRules}, for warm and cold biomes; temperate is 1.12.2's own (the same weights). */
    static void sheepSpawn(EntitySheep sheep) {
        if (sheep.world == null || sheep.world.isRemote || !ModConfig.animals.enabled || !ModConfig.animals.sheepColors) {
            return;
        }
        FarmVariant climate = FarmVariant.forBiome(sheep.world.getBiome(new BlockPos(sheep)));
        if (climate != FarmVariant.TEMPERATE) {
            sheep.setFleeceColor(sheepColor(climate, sheep.world.rand));
        }
    }

    /** Weights out of 100: three singles of 5, one of 3, and 82 for the common color (1 in 500 of those pink). */
    public static EnumDyeColor sheepColor(FarmVariant climate, Random rand) {
        EnumDyeColor[] singles;
        EnumDyeColor common;
        switch (climate) {
            case WARM:
                singles = new EnumDyeColor[]{EnumDyeColor.GRAY, EnumDyeColor.SILVER, EnumDyeColor.WHITE, EnumDyeColor.BLACK};
                common = EnumDyeColor.BROWN;
                break;
            case COLD:
                singles = new EnumDyeColor[]{EnumDyeColor.SILVER, EnumDyeColor.GRAY, EnumDyeColor.WHITE, EnumDyeColor.BROWN};
                common = EnumDyeColor.BLACK;
                break;
            default:
                singles = new EnumDyeColor[]{EnumDyeColor.BLACK, EnumDyeColor.GRAY, EnumDyeColor.SILVER, EnumDyeColor.BROWN};
                common = EnumDyeColor.WHITE;
                break;
        }
        int roll = rand.nextInt(100);
        if (roll < 5) {
            return singles[0];
        }
        if (roll < 10) {
            return singles[1];
        }
        if (roll < 15) {
            return singles[2];
        }
        if (roll < 18) {
            return singles[3];
        }
        return rand.nextInt(500) == 0 ? EnumDyeColor.PINK : common;
    }
}
