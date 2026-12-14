package com.canoestudio.retrofuturenetherupdate.compat;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.common.Content;
import com.canoestudio.retrofuturenetherupdate.netherite.NetheriteContent;
import com.golems.util.GolemConfigSet;
import com.golems.util.GolemLookup;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;

import java.io.File;

/** The Extra Golems side of {@link ExtraGolemsCompat}. Loaded only when Extra Golems is installed. */
final class ExtraGolemsContent {

    private ExtraGolemsContent() {
    }

    static void registerEntities(IForgeRegistry<EntityEntry> registry) {
        registry.register(EntityEntryBuilder.create().entity(EntityNetheriteGolem.class)
                .id(Content.id("netherite_golem"), 43).name(RetroFutureNetherUpdate.MOD_ID + ".netherite_golem")
                .tracker(64, 3, true).build());
    }

    static void init() {
        Block netherite = NetheriteContent.netheriteBlock;
        if (netherite == null) {
            return;
        }
        // Its own file next to this mod's config: Extra Golems keeps no handle on golems.cfg after its preInit.
        Configuration config = new Configuration(new File(Loader.instance().getConfigDir(),
                RetroFutureNetherUpdate.MOD_ID + "_extragolems.cfg"));
        config.load();
        // Modern Extra Golems' netherite golem: 290 health, 28 attack.
        GolemLookup.addConfig(EntityNetheriteGolem.class, new GolemConfigSet(config, "Netherite Golem", 290.0D, 28.0F));
        if (config.hasChanged()) {
            config.save();
        }
        GolemLookup.addGolem(EntityNetheriteGolem.class, netherite);
        // Future MC's netherite block, when that mod keeps its own copy alongside this one.
        Block futureMc = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("futuremc", "netherite_block"));
        if (futureMc != null && futureMc != Blocks.AIR && futureMc != netherite) {
            GolemLookup.addBlockAlias(futureMc, EntityNetheriteGolem.class);
        }
        LootTableList.register(new ResourceLocation(RetroFutureNetherUpdate.MOD_ID, "entities/netherite_golem"));
    }

}
