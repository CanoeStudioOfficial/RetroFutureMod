package com.canoestudio.retrofuturecore.wood;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraftforge.registries.IForgeRegistry;

public interface WoodRegistrar {

    <B extends Block> B block(IForgeRegistry<Block> registry, String name, B block);

    void multipart(Block block);

    <I extends Item> I blockItem(IForgeRegistry<Item> registry, Block block, I item);

    <I extends Item> I item(IForgeRegistry<Item> registry, String name, I item);
}
