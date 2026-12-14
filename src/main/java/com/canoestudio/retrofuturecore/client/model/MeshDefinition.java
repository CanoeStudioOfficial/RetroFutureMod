package com.canoestudio.retrofuturecore.client.model;

import java.util.ArrayList;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class MeshDefinition {

    private final PartDefinition root = new PartDefinition(new ArrayList<CubeListBuilder.Def>(), PartPose.ZERO);

    public PartDefinition getRoot() {
        return root;
    }
}
