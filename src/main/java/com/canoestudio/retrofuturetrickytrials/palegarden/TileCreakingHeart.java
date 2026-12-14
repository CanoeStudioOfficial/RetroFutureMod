package com.canoestudio.retrofuturetrickytrials.palegarden;

import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

public class TileCreakingHeart extends TileEntity implements ITickable {

    public static final String HOOK = "com.canoestudio.retrofuturetrickytrials.creaking.CreakingHeartHook";

    private static boolean hookLooked;
    @Nullable
    private static Method hookTick;
    @Nullable
    private static Method hookSignal;
    @Nullable
    private static Method hookRemoved;

    private boolean natural;
    private int ticker;
    private int outputSignal;
    private boolean linked;
    private NBTTagCompound link = new NBTTagCompound();
    @Nullable
    private Boolean litWith;

    public boolean isNatural() {
        return this.natural;
    }

    public void setNatural(boolean natural) {
        this.natural = natural;
        markDirty();
    }

    public NBTTagCompound link() {
        return this.link;
    }

    public int outputSignal() {
        return this.outputSignal;
    }

    private static void findHook() {
        if (hookLooked) {
            return;
        }
        hookLooked = true;
        try {
            Class<?> c = Class.forName(HOOK);
            hookTick = c.getMethod("tick", TileEntity.class, NBTTagCompound.class);
            hookSignal = c.getMethod("signal", TileEntity.class, NBTTagCompound.class);
            hookRemoved = c.getMethod("removed", TileEntity.class, NBTTagCompound.class, Entity.class);
        } catch (ClassNotFoundException e) {
            // No creaking stream in this build: hearts only wake and sleep.
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.warn("The creaking heart's hook {} is not usable; hearts will spawn no creaking.", HOOK, e);
            hookTick = hookSignal = hookRemoved = null;
        }
    }

    @Override
    public void update() {
        World world = this.world;
        if (world == null) {
            return;
        }
        boolean glow = ModConfig.paleGarden.creakingHeartGlow;
        // checkLightFor does nothing (false) until 17 blocks around are loaded: tried again next tick.
        if ((this.litWith == null || this.litWith != glow) && world.checkLightFor(EnumSkyBlock.BLOCK, this.pos)) {
            this.litWith = glow;
        }
        if (world.isRemote) {
            return;
        }
        IBlockState state = world.getBlockState(this.pos);
        if (!(state.getBlock() instanceof CreakingHeartHost)) {
            return;
        }
        CreakingHeartHost host = (CreakingHeartHost) state.getBlock();
        // Vanilla's ticker exists only while the heart is not uprooted.
        if (host.heartState(state) == BlockCreakingHeart.State.UPROOTED) {
            return;
        }
        findHook();
        int signal = call(hookSignal, 0);
        if (signal != this.outputSignal) {
            this.outputSignal = signal;
            world.updateComparatorOutputLevel(this.pos, state.getBlock());
        }
        if (this.ticker-- < 0) {
            this.ticker = world.rand.nextInt(5) + 20;
            IBlockState now = updateCreakingState(state, world, this.pos, this.linked);
            if (now != state) {
                world.setBlockState(this.pos, now, 3);
                if (host.heartState(now) == BlockCreakingHeart.State.UPROOTED) {
                    return;
                }
            }
        }
        if (hookTick != null) {
            this.linked = call(hookTick, Boolean.FALSE);
            markDirty();
        }
    }

    static IBlockState updateCreakingState(IBlockState state, World world, BlockPos pos, boolean linked) {
        CreakingHeartHost host = (CreakingHeartHost) state.getBlock();
        if (!host.hasRequiredLogs(state, world, pos) && !linked) {
            return host.withHeartState(state, BlockCreakingHeart.State.UPROOTED);
        }
        return host.withHeartState(state, BlockCreakingHeart.active(world) ? BlockCreakingHeart.State.AWAKE : BlockCreakingHeart.State.DORMANT);
    }

    @SuppressWarnings("unchecked")
    private <T> T call(@Nullable Method method, T otherwise) {
        if (method == null) {
            return otherwise;
        }
        try {
            Object out = method.invoke(null, this, this.link);
            return out == null ? otherwise : (T) out;
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.warn("The creaking heart's hook failed at {}.", this.pos, e);
            return otherwise;
        }
    }

    public void removed(@Nullable Entity by) {
        findHook();
        if (hookRemoved != null && this.world != null && !this.world.isRemote) {
            try {
                hookRemoved.invoke(null, this, this.link, by);
            } catch (ReflectiveOperationException | RuntimeException e) {
                RetroFutureTrickyTrials.LOGGER.warn("The creaking heart's hook failed at {}.", this.pos, e);
            }
        }
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        // Another mod's heart may change blocks as it changes (awake by night): it stays the same heart.
        return oldState.getBlock() != newState.getBlock()
                && !(oldState.getBlock() instanceof CreakingHeartHost && newState.getBlock() instanceof CreakingHeartHost);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.natural = tag.getBoolean("Natural");
        this.linked = tag.getBoolean("Linked");
        this.link = tag.getCompoundTag("Creaking");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("Natural", this.natural);
        tag.setBoolean("Linked", this.linked);
        tag.setTag("Creaking", this.link);
        return tag;
    }
}
