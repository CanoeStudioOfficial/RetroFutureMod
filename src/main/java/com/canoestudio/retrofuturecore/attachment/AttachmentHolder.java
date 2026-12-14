package com.canoestudio.retrofuturecore.attachment;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.INBTSerializable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

import javax.annotation.Nullable;

public final class AttachmentHolder implements INBTSerializable<NBTTagCompound> {

    final Object owner;
    @Nullable
    private Map<ResourceLocation, Object> values;
    @Nullable
    private NBTTagCompound unread;

    AttachmentHolder(Object owner) {
        this.owner = owner;
    }

    public Object owner() {
        return this.owner;
    }

    // ---- reading and writing ---------------------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    public <T> T get(AttachmentType<T> type) {
        ResourceLocation id = Attachments.idOf(type);
        Object v = readIn(type, id);
        if (v == null) {
            v = type.createDefault();
            if (v != null) {
                values().put(id, v);
                dirty(null);
            }
        }
        return (T) v;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    public <T> T getExisting(AttachmentType<T> type) {
        return (T) readIn(type, Attachments.idOf(type));
    }

    public boolean has(AttachmentType<?> type) {
        return readIn(type, Attachments.idOf(type)) != null;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    public <T> T set(AttachmentType<T> type, @Nullable T value) {
        if (value == null) {
            return remove(type);
        }
        ResourceLocation id = Attachments.idOf(type);
        Object old = readIn(type, id);
        values().put(id, value);
        changed(type);
        return (T) old;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    public <T> T remove(AttachmentType<T> type) {
        ResourceLocation id = Attachments.idOf(type);
        Object old = readIn(type, id);
        if (old == null) {
            return null;
        }
        this.values.remove(id);
        changed(type);
        return (T) old;
    }

    public <T> T update(AttachmentType<T> type, UnaryOperator<T> fn) {
        T next = fn.apply(get(type));
        set(type, next);
        return next;
    }

    public void markChanged(AttachmentType<?> type) {
        changed(type);
    }

    public List<ResourceLocation> ids() {
        List<ResourceLocation> out = new ArrayList<ResourceLocation>();
        if (this.values != null) {
            out.addAll(this.values.keySet());
        }
        if (this.unread != null) {
            for (String key : this.unread.getKeySet()) {
                ResourceLocation id = new ResourceLocation(key);
                if (!out.contains(id)) {
                    out.add(id);
                }
            }
        }
        return Collections.unmodifiableList(out);
    }

    private Map<ResourceLocation, Object> values() {
        if (this.values == null) {
            this.values = new LinkedHashMap<ResourceLocation, Object>(4);
        }
        return this.values;
    }

    @Nullable
    private Object readIn(AttachmentType<?> type, ResourceLocation id) {
        if (this.values != null) {
            Object v = this.values.get(id);
            if (v != null) {
                return v;
            }
        }
        if (this.unread != null) {
            String key = id.toString();
            if (this.unread.hasKey(key)) {
                NBTBase nbt = this.unread.getTag(key);
                this.unread.removeTag(key);
                if (this.unread.isEmpty()) {
                    this.unread = null;
                }
                Object v = decode(type, nbt);
                if (v != null) {
                    values().put(id, v);
                }
                return v;
            }
        }
        return null;
    }

    @Nullable
    static <T> T decode(AttachmentType<T> type, NBTBase nbt) {
        try {
            return type.codec().read(nbt);
        } catch (RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Attachment {}: could not read {}, using the default ({})", type.id(), nbt, e.toString());
            return null;
        }
    }

    @Nullable
    static <T> NBTBase encode(AttachmentType<T> type, Object value) {
        @SuppressWarnings("unchecked")
        T t = (T) value;
        try {
            return type.codec().write(t);
        } catch (RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Attachment {}: could not write {} ({})", type.id(), value, e.toString());
            return null;
        }
    }

    private void changed(AttachmentType<?> type) {
        dirty(type);
    }

    private void dirty(@Nullable AttachmentType<?> type) {
        World world = Attachments.worldOf(this.owner);
        if (world == null || world.isRemote) {
            return;
        }
        if (this.owner instanceof TileEntity) {
            TileEntity te = (TileEntity) this.owner;
            if (te.hasWorld() && te.getWorld().isBlockLoaded(te.getPos())) {
                te.getWorld().markChunkDirty(te.getPos(), te);
            }
        } else if (this.owner instanceof Chunk) {
            ((Chunk) this.owner).markDirty();
        }
        // Entities save their capabilities every time; a world's are always saved (WorldCapabilityData is always dirty).
        if (type != null && type.syncMode() != SyncMode.NONE) {
            AttachmentSync.queue(this, type);
        }
    }

    // ---- saving ----------------------------------------------------------------------------------------------

    @Override
    public NBTTagCompound serializeNBT() {
        NBTTagCompound tag = this.unread == null ? new NBTTagCompound() : this.unread.copy();
        if (this.values != null) {
            for (Map.Entry<ResourceLocation, Object> e : this.values.entrySet()) {
                AttachmentType<?> type = Attachments.type(e.getKey());
                if (type == null) {
                    continue;
                }
                NBTBase nbt = encode(type, e.getValue());
                if (nbt != null) {
                    tag.setTag(e.getKey().toString(), nbt);
                }
            }
        }
        return tag;
    }

    @Override
    public void deserializeNBT(NBTTagCompound nbt) {
        this.values = null;
        this.unread = nbt.isEmpty() ? null : nbt.copy();
    }

    void copyFrom(AttachmentHolder old, boolean death) {
        for (ResourceLocation id : old.ids()) {
            AttachmentType<?> type = Attachments.type(id);
            if (type == null) {
                if (!death && old.unread != null && old.unread.hasKey(id.toString())) {
                    if (this.unread == null) {
                        this.unread = new NBTTagCompound();
                    }
                    this.unread.setTag(id.toString(), old.unread.getTag(id.toString()).copy());
                }
                continue;
            }
            if (death && !type.copiesOnDeath()) {
                continue;
            }
            copyOne(old, type);
        }
    }

    private <T> void copyOne(AttachmentHolder old, AttachmentType<T> type) {
        T v = old.getExisting(type);
        if (v == null) {
            return;
        }
        NBTBase nbt = encode(type, v);
        T copy = nbt == null ? null : decode(type, nbt);
        if (copy != null) {
            set(type, copy);
        }
    }

    List<AttachmentType<?>> syncedTypes() {
        List<AttachmentType<?>> out = new ArrayList<AttachmentType<?>>();
        for (ResourceLocation id : ids()) {
            AttachmentType<?> type = Attachments.type(id);
            if (type != null && type.syncMode() != SyncMode.NONE && has(type)) {
                out.add(type);
            }
        }
        return out;
    }

    @Nullable
    NBTBase syncTag(AttachmentType<?> type) {
        Object v = readIn(type, Attachments.idOf(type));
        return v == null ? null : encode(type, v);
    }

    public <T> void applyFromServer(AttachmentType<T> type, @Nullable NBTBase nbt) {
        ResourceLocation id = Attachments.idOf(type);
        if (nbt == null) {
            if (this.values != null) {
                this.values.remove(id);
            }
            return;
        }
        T v = decode(type, nbt);
        if (v != null) {
            values().put(id, v);
        }
    }

    @Override
    public String toString() {
        String what = this.owner instanceof Entity ? "entity " + ((Entity) this.owner).getEntityId()
                : this.owner == null ? "null" : this.owner.getClass().getSimpleName();
        return "AttachmentHolder[" + what + "]";
    }
}
