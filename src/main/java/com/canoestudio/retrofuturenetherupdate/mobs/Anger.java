package com.canoestudio.retrofuturenetherupdate.mobs;

import com.canoestudio.retrofuturenetherupdate.common.Content;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;

import javax.annotation.Nullable;
import java.util.UUID;
import java.util.concurrent.Callable;

public final class Anger {

    static final ResourceLocation KEY = Content.id("anger");

    @CapabilityInject(Anger.class)
    static Capability<Anger> CAP = null;

    int remaining;
    @Nullable
    UUID target;
    int firstSoundIn;
    int alertIn;

    @Nullable
    EntityLivingBase knownTarget;
    boolean installed;

    public boolean isAngry() {
        return this.remaining > 0;
    }

    public boolean isAngryAt(@Nullable EntityLivingBase entity) {
        if (entity == null || !EntitySelectors.CAN_AI_TARGET.apply(entity)) {
            return false;
        }
        if (entity instanceof net.minecraft.entity.player.EntityPlayer && this.target == null && isAngry()
                && com.canoestudio.retrofuturenetherupdate.common.AngerGameRules.universalAnger(entity.world)) {
            return true;
        }
        return entity.getUniqueID().equals(this.target);
    }

    public int remaining() {
        return this.remaining;
    }

    @Nullable
    public UUID target() {
        return this.target;
    }

    @Nullable
    public static Anger of(Entity entity) {
        return CAP == null ? null : entity.getCapability(CAP, null);
    }

    NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("AngerTime", this.remaining);
        if (this.target != null) {
            tag.setUniqueId("AngryAt", this.target);
        }
        return tag;
    }

    void read(NBTTagCompound tag) {
        this.remaining = tag.getInteger("AngerTime");
        this.target = tag.hasUniqueId("AngryAt") ? tag.getUniqueId("AngryAt") : null;
    }

    static void register() {
        CapabilityManager.INSTANCE.register(Anger.class, new Capability.IStorage<Anger>() {
            @Override
            public NBTBase writeNBT(Capability<Anger> capability, Anger instance, EnumFacing side) {
                return instance.write();
            }

            @Override
            public void readNBT(Capability<Anger> capability, Anger instance, EnumFacing side, NBTBase nbt) {
                if (nbt instanceof NBTTagCompound) {
                    instance.read((NBTTagCompound) nbt);
                }
            }
        }, new Callable<Anger>() {
            @Override
            public Anger call() {
                return new Anger();
            }
        });
    }

    static final class Provider implements ICapabilitySerializable<NBTTagCompound> {
        private final Anger anger = new Anger();

        @Override
        public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
            return capability == CAP;
        }

        @Override
        @Nullable
        public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
            return capability == CAP ? CAP.<T>cast(this.anger) : null;
        }

        @Override
        public NBTTagCompound serializeNBT() {
            return this.anger.write();
        }

        @Override
        public void deserializeNBT(NBTTagCompound nbt) {
            this.anger.read(nbt);
        }
    }
}
