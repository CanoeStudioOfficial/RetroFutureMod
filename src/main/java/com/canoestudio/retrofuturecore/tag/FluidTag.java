package com.canoestudio.retrofuturecore.tag;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

public final class FluidTag extends Tag<Fluid> {

    FluidTag(ResourceLocation id) {
        super(TagRegistry.FLUID, id);
    }

    public boolean contains(FluidStack stack) {
        return stack != null && contains(stack.getFluid());
    }

    public boolean contains(IBlockState state) {
        return state != null && contains(FluidRegistry.lookupFluidForBlock(state.getBlock()));
    }

    @Override
    protected boolean add(TagEntry entry, Contents<Fluid> out) {
        String path = entry.id.substring(entry.id.indexOf(':') + 1);
        Fluid fluid = FluidRegistry.getFluid(path);
        if (fluid == null) {
            fluid = FluidRegistry.getFluid(entry.id);
        }
        if (fluid == null) {
            return false;
        }
        out.addWhole(fluid);
        return true;
    }
}
