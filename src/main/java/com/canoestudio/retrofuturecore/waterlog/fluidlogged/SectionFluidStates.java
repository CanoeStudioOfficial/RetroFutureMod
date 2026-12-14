package com.canoestudio.retrofuturecore.waterlog.fluidlogged;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.terrain.WorldHeights;

import git.jbredwards.fluidlogged_api.api.capability.IFluidStateCapability;
import git.jbredwards.fluidlogged_api.api.capability.IFluidStateContainer;
import git.jbredwards.fluidlogged_api.api.util.FluidState;
import git.jbredwards.fluidlogged_api.mod.FluidloggedAPI;
import git.jbredwards.fluidlogged_api.mod.asm.iface.IHardcodedCapability;
import git.jbredwards.fluidlogged_api.mod.common.capability.FluidStateCapabilityVanilla;
import git.jbredwards.fluidlogged_api.mod.common.message.SMessageSyncFluidStates;
import it.unimi.dsi.fastutil.chars.AbstractChar2ObjectMap;
import it.unimi.dsi.fastutil.chars.Char2ObjectMap;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTPrimitive;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

public final class SectionFluidStates implements IFluidStateCapability {

    public static final String EXTENDED = "retrofuturecore:extended";

    private static boolean warned;

    private final int chunkX;
    private final int chunkZ;
    private final int minSection;
    private final Section[] sections;

    public static final class Section extends FluidStateCapabilityVanilla {

        private final int baseY;

        Section(int chunkX, int chunkZ, int sectionY) {
            super(chunkX, chunkZ);
            this.baseY = sectionY << 4;
        }

        public int baseY() {
            return this.baseY;
        }

        @Override
        public int serializeY(int y) {
            return (y & 15) << 8;
        }

        @Override
        public int deserializeY(char serializedPos) {
            return this.baseY | serializedPos >> 8 & 15;
        }
    }

    public SectionFluidStates(int chunkX, int chunkZ, int minY, int maxY) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.minSection = minY >> 4;
        int count = Math.max(1, ((maxY + 15) >> 4) - this.minSection);
        this.sections = new Section[count];
        for (int i = 0; i < count; i++) {
            this.sections[i] = new Section(chunkX, chunkZ, this.minSection + i);
        }
    }

    public static void install(Chunk chunk) {
        World world = chunk.getWorld();
        if (world == null || !WorldHeights.isCavesAndCliffsExtended(world)) {
            return;
        }
        IHardcodedCapability holder = (IHardcodedCapability) (Object) chunk;
        IFluidStateCapability current = holder.getFluidStateCapability();
        if (current == null || current.getClass() != FluidStateCapabilityVanilla.class) {
            return;
        }
        if (!((FluidStateCapabilityVanilla) current).getSerializedPositions().isEmpty()) {
            // Nothing writes before the constructor ends; if something did, keep its water.
            if (!warned) {
                warned = true;
                RetroFutureCore.LOGGER.warn("A chunk had Fluidlogged API water before it was made; its water stays in "
                        + "Fluidlogged API's store (y 0-255 only).");
            }
            return;
        }
        holder.setFluidStateCapability(new SectionFluidStates(chunk.x, chunk.z, WorldHeights.minY(world),
                WorldHeights.maxYExclusive(world)));
    }

    static void register() {
        MinecraftForge.EVENT_BUS.register(new SectionFluidStates.Sync());
    }

    @Override
    public IFluidStateContainer getContainer(int y) {
        int i = (y >> 4) - this.minSection;
        if (i >= 0 && i < this.sections.length) {
            return this.sections[i];
        }
        return new Section(this.chunkX, this.chunkZ, y >> 4);
    }

    public Section[] sections() {
        return this.sections.clone();
    }

    public int size() {
        int n = 0;
        for (Section s : this.sections) {
            n += s.getSerializedPositions().size();
        }
        return n;
    }

    @Override
    public NBTBase serializeNBT() {
        NBTTagList inside = new NBTTagList();
        NBTTagList outside = new NBTTagList();
        for (Section section : this.sections) {
            final NBTTagList into = section.baseY() >= 0 && section.baseY() < 256 ? inside : outside;
            section.forEach((pos, fluidState) -> {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setLong("pos", section.deserializePos(pos).toLong());
                tag.setString("id", String.valueOf(fluidState.getBlock().getRegistryName()));
                if (fluidState.getMetadata() != 0) {
                    tag.setInteger("meta", fluidState.getMetadata());
                }
                into.appendTag(tag);
            });
        }
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setTag("data", inside);
        if (!outside.isEmpty()) {
            nbt.setTag(EXTENDED, outside);
        }
        nbt.setInteger("version", 2);
        return nbt;
    }

    @Override
    public void deserializeNBT(NBTBase nbtIn) {
        if (nbtIn instanceof NBTTagCompound) {
            NBTTagCompound nbt = (NBTTagCompound) nbtIn;
            int version = nbt.getInteger("version");
            if (version != 1 && version != 2) {
                RetroFutureCore.LOGGER.warn("Chunk [{}, {}]: unknown Fluidlogged API data version {}; its water is not read.",
                        this.chunkX, this.chunkZ, version);
                return;
            }
            read(nbt.getTagList("data", Constants.NBT.TAG_COMPOUND));
            read(nbt.getTagList(EXTENDED, Constants.NBT.TAG_COMPOUND));
        } else if (nbtIn instanceof NBTTagList) {
            // Fluidlogged API's oldest format: a list of {id, pos (long)}.
            for (NBTBase base : (NBTTagList) nbtIn) {
                if (base instanceof NBTTagCompound) {
                    NBTTagCompound tag = (NBTTagCompound) base;
                    if (tag.hasKey("id", Constants.NBT.TAG_STRING) && tag.hasKey("pos", Constants.NBT.TAG_LONG)) {
                        Block block = Block.getBlockFromName(tag.getString("id"));
                        if (block != null) {
                            set(BlockPos.fromLong(tag.getLong("pos")), FluidState.of(block));
                        }
                    }
                }
            }
        }
    }

    private void read(NBTTagList list) {
        for (NBTBase base : list) {
            NBTTagCompound tag = (NBTTagCompound) base;
            if (!tag.hasKey("id", Constants.NBT.TAG_STRING) || !tag.hasKey("pos", Constants.NBT.TAG_ANY_NUMERIC)) {
                continue;
            }
            Block block = Block.getBlockFromName(tag.getString("id"));
            if (block == null) {
                continue;
            }
            NBTPrimitive posTag = (NBTPrimitive) tag.getTag("pos");
            BlockPos pos;
            if (posTag instanceof NBTTagLong) {
                pos = BlockPos.fromLong(posTag.getLong());
            } else {
                // Fluidlogged API's own store: x in bits 0-3, z in 4-7, y (0-255) in 8-15.
                char c = (char) posTag.getInt();
                pos = new BlockPos(this.chunkX << 4 | c & 15, c >> 8, this.chunkZ << 4 | c >> 4 & 15);
            }
            @SuppressWarnings("deprecation")
            FluidState state = FluidState.of(block.getStateFromMeta(tag.getInteger("meta")));
            set(pos, state);
        }
    }

    private void set(BlockPos pos, FluidState state) {
        getContainer(pos.getY()).setFluidState(pos, state);
    }

    public List<SMessageSyncFluidStates> syncMessages() {
        List<SMessageSyncFluidStates> out = new ArrayList<SMessageSyncFluidStates>();
        for (Section section : this.sections) {
            if (section.baseY() == 0 || section.getSerializedPositions().isEmpty()) {
                continue;
            }
            out.add(message(section));
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    static SMessageSyncFluidStates message(Section section) {
        SMessageSyncFluidStates message = new SMessageSyncFluidStates();
        final List<Char2ObjectMap.Entry<FluidState>> data = new ArrayList<Char2ObjectMap.Entry<FluidState>>();
        section.forEach((pos, fluidState) -> data.add(new AbstractChar2ObjectMap.BasicEntry<FluidState>(pos, fluidState)));
        message.data = data.toArray(new Char2ObjectMap.Entry[0]);
        message.chunkX = section.deserializeX((char) 0) >> 4;
        message.chunkZ = section.deserializeZ((char) 0) >> 4;
        message.indexY = section.baseY();
        message.layersLength = section.layers.length;
        message.lowestYPos = section.lowestYPos;
        message.isValid = true;
        return message;
    }

    public static final class Sync {

        @SubscribeEvent
        public void watch(ChunkWatchEvent.Watch event) {
            Chunk chunk = event.getChunkInstance();
            if (chunk == null) {
                return;
            }
            IFluidStateCapability cap = ((IHardcodedCapability) (Object) chunk).getFluidStateCapability();
            if (!(cap instanceof SectionFluidStates)) {
                return;
            }
            EntityPlayerMP player = event.getPlayer();
            for (SMessageSyncFluidStates message : ((SectionFluidStates) cap).syncMessages()) {
                FluidloggedAPI.WRAPPER.sendTo(message, player);
            }
        }
    }
}
