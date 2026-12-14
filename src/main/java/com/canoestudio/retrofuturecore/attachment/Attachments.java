package com.canoestudio.retrofuturecore.attachment;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilityProvider;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

import javax.annotation.Nullable;

public final class Attachments {

    @CapabilityInject(AttachmentHolder.class)
    public static Capability<AttachmentHolder> CAPABILITY = null;

    public static final ResourceLocation KEY = new ResourceLocation("retrofuturecore", "attachments");

    private static final Map<ResourceLocation, AttachmentType<?>> TYPES = new LinkedHashMap<ResourceLocation, AttachmentType<?>>();

    private Attachments() {
    }

    public static synchronized <T> AttachmentType<T> register(ResourceLocation id, AttachmentType<T> type) {
        if (id == null || type == null) {
            throw new IllegalArgumentException("attachment id and type must not be null");
        }
        if (TYPES.containsKey(id)) {
            throw new IllegalStateException("attachment " + id + " is already registered");
        }
        type.setId(id);
        TYPES.put(id, type);
        return type;
    }

    public static <T> AttachmentType<T> register(ResourceLocation id, AttachmentType.Builder<T> builder) {
        return register(id, builder.build());
    }

    public static <T> AttachmentType<T> register(String id, AttachmentType.Builder<T> builder) {
        return register(new ResourceLocation(id), builder.build());
    }

    @Nullable
    public static AttachmentType<?> type(ResourceLocation id) {
        return TYPES.get(id);
    }

    public static Collection<AttachmentType<?>> types() {
        return Collections.unmodifiableCollection(TYPES.values());
    }

    static ResourceLocation idOf(AttachmentType<?> type) {
        ResourceLocation id = type.id();
        if (id == null) {
            throw new IllegalStateException("attachment type used before Attachments.register");
        }
        return id;
    }

    // ---- holders ---------------------------------------------------------------------------------------------

    @Nullable
    public static AttachmentHolder holder(@Nullable ICapabilityProvider provider) {
        if (provider == null || CAPABILITY == null) {
            return null;
        }
        return provider.getCapability(CAPABILITY, null);
    }

    static AttachmentHolder require(ICapabilityProvider provider) {
        AttachmentHolder h = holder(provider);
        if (h == null) {
            throw new IllegalArgumentException("not an attachment holder: " + provider);
        }
        return h;
    }

    public static <T> T get(ICapabilityProvider holder, AttachmentType<T> type) {
        return type.get(holder);
    }

    @Nullable
    public static <T> T set(ICapabilityProvider holder, AttachmentType<T> type, T value) {
        return type.set(holder, value);
    }

    public static boolean has(ICapabilityProvider holder, AttachmentType<?> type) {
        return type.has(holder);
    }

    @Nullable
    public static <T> T remove(ICapabilityProvider holder, AttachmentType<T> type) {
        return type.remove(holder);
    }

    public static <T> T update(ICapabilityProvider holder, AttachmentType<T> type, UnaryOperator<T> fn) {
        return type.update(holder, fn);
    }

    @Nullable
    static World worldOf(Object owner) {
        if (owner instanceof Entity) {
            return ((Entity) owner).world;
        }
        if (owner instanceof TileEntity) {
            return ((TileEntity) owner).getWorld();
        }
        if (owner instanceof Chunk) {
            return ((Chunk) owner).getWorld();
        }
        if (owner instanceof World) {
            return (World) owner;
        }
        return null;
    }

    // ---- setup -----------------------------------------------------------------------------------------------

    public static void init() {
        CapabilityManager.INSTANCE.register(AttachmentHolder.class, new Capability.IStorage<AttachmentHolder>() {
            @Override
            public NBTBase writeNBT(Capability<AttachmentHolder> capability, AttachmentHolder instance, EnumFacing side) {
                return instance.serializeNBT();
            }

            @Override
            public void readNBT(Capability<AttachmentHolder> capability, AttachmentHolder instance, EnumFacing side, NBTBase nbt) {
                if (nbt instanceof NBTTagCompound) {
                    instance.deserializeNBT((NBTTagCompound) nbt);
                }
            }
        }, () -> new AttachmentHolder(null));
        AttachmentSync.init();
        MinecraftForge.EVENT_BUS.register(new AttachmentEvents());
    }
}
