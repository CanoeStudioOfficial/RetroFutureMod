package com.canoestudio.retrofuturetrailsandtales.presentation1205.client;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

@SideOnly(Side.CLIENT)
public interface SystemToastView {
    String title();

    @Nullable
    String message();

    int width();

    int height();
}
