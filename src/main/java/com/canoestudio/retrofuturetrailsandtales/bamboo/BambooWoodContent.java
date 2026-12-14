package com.canoestudio.retrofuturetrailsandtales.bamboo;

import com.canoestudio.retrofuturecore.ownership.BlockOwnership;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.Content;
import com.canoestudio.retrofuturetrailsandtales.common.Owners;
import com.canoestudio.retrofuturetrailsandtales.common.wood.AxeStripping;
import com.canoestudio.retrofuturecore.wood.WoodKind;
import com.canoestudio.retrofuturecore.wood.WoodSet;
import com.canoestudio.retrofuturetrailsandtales.common.wood.SignTile;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.ShapedOreRecipe;

@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class BambooWoodContent {

    public static final WoodKind BAMBOO = new WoodKind(RetroFutureTrailsAndTales.MOD_ID, "bamboo", "bamboo_wood", MapColor.YELLOW, MapColor.FOLIAGE);

    public static WoodSet set;

    private BambooWoodContent() {
    }

    public static boolean enabled() {
        return ModConfig.bamboo.enabled;
    }

    public static void preInit() {
        if (enabled()) {
            BlockOwnership.declare(RetroFutureTrailsAndTales.MOD_ID, "bamboo_block", "stripped_bamboo_block",
                    "bamboo_planks", "bamboo_mosaic", "bamboo_stairs", "bamboo_mosaic_stairs", "bamboo_slab",
                    "bamboo_mosaic_slab", "bamboo_fence", "bamboo_fence_gate", "bamboo_door", "bamboo_trapdoor",
                    "bamboo_pressure_plate", "bamboo_button", "bamboo_sign", "bamboo_wall_sign");
        }
    }

    public static Item bambooItem() {
        Item theirs = Owners.theirs(Owners.VILLAGE_AND_PILLAGE, "bamboo");
        return theirs != null ? theirs : Owners.ours("bamboo");
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        if (!enabled()) {
            return;
        }
        set = WoodSet.bamboo(BAMBOO).waterloggable().sign(SignTile.class, SignTile::new).build(Content.WOOD);
        set.registerBlocks(event.getRegistry());
        AxeStripping.add(set.stripping());
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (enabled()) {
            set.registerItems(event.getRegistry());
        }
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        if (!enabled()) {
            return;
        }
        set.registerRecipes(event.getRegistry());
        Item bamboo = bambooItem();
        if (bamboo != null) {
            ResourceLocation id = Content.id("bamboo_block");
            event.getRegistry().register(new ShapedOreRecipe(id, new ItemStack(set.log), "###", "###", "###", '#', bamboo)
                    .setRegistryName(id));
        } else {
            RetroFutureTrailsAndTales.LOGGER.info("No mod adds bamboo: the block of bamboo has no recipe.");
        }
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (enabled()) {
            for (SoundEvent e : BAMBOO.soundEvents()) {
                event.getRegistry().register(e);
            }
        }
    }
}
