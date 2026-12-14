package com.canoestudio.retrofuturecore.attachment;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.INBTSerializable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import javax.annotation.Nullable;

public final class AttachmentType<T> {

    private final Supplier<T> defaultValue;
    private final NbtCodec<T> codec;
    private final boolean copyOnDeath;
    private final SyncMode sync;
    private ResourceLocation id;

    private AttachmentType(Builder<T> b) {
        this.defaultValue = b.defaultValue;
        this.codec = b.codec;
        this.copyOnDeath = b.copyOnDeath;
        this.sync = b.sync;
    }

    // ---- builders --------------------------------------------------------------------------------------------

    public static <T> Builder<T> builder(Supplier<T> defaultValue, NbtCodec<T> codec) {
        return new Builder<T>(defaultValue, codec);
    }

    public static Builder<Integer> ofInt(final int defaultValue) {
        return builder(() -> defaultValue, NbtCodec.INT);
    }

    public static Builder<Long> ofLong(final long defaultValue) {
        return builder(() -> defaultValue, NbtCodec.LONG);
    }

    public static Builder<Float> ofFloat(final float defaultValue) {
        return builder(() -> defaultValue, NbtCodec.FLOAT);
    }

    public static Builder<Double> ofDouble(final double defaultValue) {
        return builder(() -> defaultValue, NbtCodec.DOUBLE);
    }

    public static Builder<Boolean> ofBoolean(final boolean defaultValue) {
        return builder(() -> defaultValue, NbtCodec.BOOLEAN);
    }

    public static Builder<String> ofString(final String defaultValue) {
        return builder(() -> defaultValue, NbtCodec.STRING);
    }

    public static Builder<NBTTagCompound> ofNbt() {
        return builder(NBTTagCompound::new, NbtCodec.COMPOUND);
    }

    public static <E> Builder<List<E>> ofList(NbtCodec<E> element) {
        return builder(ArrayList::new, NbtCodec.list(element));
    }

    public static <S extends INBTSerializable<N>, N extends NBTBase> Builder<S> ofSerializable(Supplier<S> factory) {
        return builder(factory, NbtCodec.serializable(factory));
    }

    public static final class Builder<T> {
        private final Supplier<T> defaultValue;
        private final NbtCodec<T> codec;
        private boolean copyOnDeath;
        private SyncMode sync = SyncMode.NONE;

        private Builder(Supplier<T> defaultValue, NbtCodec<T> codec) {
            if (defaultValue == null || codec == null) {
                throw new IllegalArgumentException("an attachment needs a default and a codec");
            }
            this.defaultValue = defaultValue;
            this.codec = codec;
        }

        public Builder<T> copyOnDeath() {
            this.copyOnDeath = true;
            return this;
        }

        public Builder<T> sync(SyncMode mode) {
            this.sync = mode == null ? SyncMode.NONE : mode;
            return this;
        }

        public AttachmentType<T> build() {
            return new AttachmentType<T>(this);
        }
    }

    // ---- what it is ------------------------------------------------------------------------------------------

    @Nullable
    public ResourceLocation id() {
        return this.id;
    }

    void setId(ResourceLocation id) {
        if (this.id != null) {
            throw new IllegalStateException("attachment type already registered as " + this.id);
        }
        this.id = id;
    }

    public T createDefault() {
        return this.defaultValue.get();
    }

    public NbtCodec<T> codec() {
        return this.codec;
    }

    public boolean copiesOnDeath() {
        return this.copyOnDeath;
    }

    public SyncMode syncMode() {
        return this.sync;
    }

    // ---- shortcuts on a holder -------------------------------------------------------------------------------

    public T get(ICapabilityProvider holder) {
        return Attachments.require(holder).get(this);
    }

    @Nullable
    public T getExisting(ICapabilityProvider holder) {
        AttachmentHolder h = Attachments.holder(holder);
        return h == null ? null : h.getExisting(this);
    }

    @Nullable
    public T set(ICapabilityProvider holder, T value) {
        return Attachments.require(holder).set(this, value);
    }

    public boolean has(ICapabilityProvider holder) {
        AttachmentHolder h = Attachments.holder(holder);
        return h != null && h.has(this);
    }

    @Nullable
    public T remove(ICapabilityProvider holder) {
        AttachmentHolder h = Attachments.holder(holder);
        return h == null ? null : h.remove(this);
    }

    public T update(ICapabilityProvider holder, UnaryOperator<T> fn) {
        return Attachments.require(holder).update(this, fn);
    }

    public void markChanged(ICapabilityProvider holder) {
        Attachments.require(holder).markChanged(this);
    }

    @Override
    public String toString() {
        return "AttachmentType[" + this.id + "]";
    }
}
