package com.canoestudio.retrofuturetrailsandtales.wolf;

import com.canoestudio.retrofuturetrailsandtales.common.Content;

import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;

import javax.annotation.Nullable;

public final class WolfData {

    public static final ResourceLocation KEY = Content.id("wolf");

    @CapabilityInject(WolfData.class)
    public static Capability<WolfData> CAPABILITY;

    @Nullable
    public WolfVariant variant;
    public ItemStack armor = ItemStack.EMPTY;
    public boolean health40;

    static void register() {
        CapabilityManager.INSTANCE.register(WolfData.class, new Capability.IStorage<WolfData>() {
            @Override
            public NBTBase writeNBT(Capability<WolfData> capability, WolfData instance, EnumFacing side) {
                return instance.write();
            }

            @Override
            public void readNBT(Capability<WolfData> capability, WolfData instance, EnumFacing side, NBTBase nbt) {
                if (nbt instanceof NBTTagCompound) {
                    instance.read((NBTTagCompound) nbt);
                }
            }
        }, WolfData::new);
    }

    @Nullable
    public static WolfData of(EntityWolf wolf) {
        return CAPABILITY == null ? null : wolf.getCapability(CAPABILITY, null);
    }

    public WolfVariant variantOrPale() {
        return this.variant == null ? WolfVariant.PALE : this.variant;
    }

    public boolean hasArmor() {
        return !this.armor.isEmpty();
    }

    NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        if (this.variant != null) {
            tag.setString("variant", this.variant.id());
        }
        if (!this.armor.isEmpty()) {
            tag.setTag("body_armor", this.armor.writeToNBT(new NBTTagCompound()));
        }
        if (this.health40) {
            tag.setBoolean("health40", true);
        }
        return tag;
    }

    void read(NBTTagCompound tag) {
        if (tag.hasKey("variant", 8)) {
            WolfVariant v = WolfVariant.byId(tag.getString("variant"));
            this.variant = v == null ? WolfVariant.PALE : v;
        }
        this.armor = tag.hasKey("body_armor", 10) ? new ItemStack(tag.getCompoundTag("body_armor")) : ItemStack.EMPTY;
        this.health40 = tag.getBoolean("health40");
    }

    static final class Provider implements ICapabilitySerializable<NBTTagCompound> {
        private final WolfData data = new WolfData();

        @Override
        public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
            return capability == CAPABILITY;
        }

        @Override
        @Nullable
        public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
            return capability == CAPABILITY ? CAPABILITY.cast(this.data) : null;
        }

        @Override
        public NBTTagCompound serializeNBT() {
            return this.data.write();
        }

        @Override
        public void deserializeNBT(NBTTagCompound nbt) {
            this.data.read(nbt);
        }
    }
}
