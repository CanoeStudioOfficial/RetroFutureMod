package com.canoestudio.retrofuturetrickytrials.decor;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.ISubtypeRegistry;
import mezz.jei.api.JEIPlugin;
import net.minecraft.init.Items;

@JEIPlugin
public final class PaintingsJei implements IModPlugin {

    @Override
    public void registerItemSubtypes(ISubtypeRegistry registry) {
        if (!DecorContent.enabled()) {
            return;
        }
        registry.registerSubtypeInterpreter(Items.PAINTING, stack -> {
            PaintingItems.Entry entry = PaintingItems.of(stack);
            return entry == null ? ISubtypeRegistry.ISubtypeInterpreter.NONE : entry.name;
        });
    }
}
