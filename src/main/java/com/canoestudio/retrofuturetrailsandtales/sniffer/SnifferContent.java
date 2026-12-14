package com.canoestudio.retrofuturetrailsandtales.sniffer;

import com.canoestudio.retrofuturecore.ownership.BlockOwnership;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.BlockPotted;
import com.canoestudio.retrofuturetrailsandtales.common.Content;
import com.canoestudio.retrofuturetrailsandtales.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityParrot;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSeeds;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class SnifferContent {

    public static final int SNIFFER_ID = 5;

    private static final Set<String> FAMILY_DIGGABLE = new HashSet<String>(Arrays.asList(
            "rooted_dirt", "moss_block", "mud", "muddy_mangrove_roots"));
    private static final String HATCH_BOOST = "moss_block";
    private static final Set<String> FAMILY = new HashSet<String>(Arrays.asList(
            Owners.CAVES_AND_CLIFFS, Owners.WILD_UPDATE));

    private static final List<SoundEvent> SOUNDS = new ArrayList<SoundEvent>();
    public static final SoundEvent DEATH = sound("entity.sniffer.death");
    public static final SoundEvent DIGGING = sound("entity.sniffer.digging");
    public static final SoundEvent DIGGING_STOP = sound("entity.sniffer.digging_stop");
    public static final SoundEvent DROP_SEED = sound("entity.sniffer.drop_seed");
    public static final SoundEvent EAT = sound("entity.sniffer.eat");
    public static final SoundEvent HAPPY = sound("entity.sniffer.happy");
    public static final SoundEvent HURT = sound("entity.sniffer.hurt");
    public static final SoundEvent IDLE = sound("entity.sniffer.idle");
    public static final SoundEvent SCENTING = sound("entity.sniffer.scenting");
    public static final SoundEvent SEARCHING = sound("entity.sniffer.searching");
    public static final SoundEvent SNIFFING = sound("entity.sniffer.sniffing");
    public static final SoundEvent STEP = sound("entity.sniffer.step");
    public static final SoundEvent EGG_CRACK = sound("block.sniffer_egg.crack");
    public static final SoundEvent EGG_HATCH = sound("block.sniffer_egg.hatch");
    public static final SoundEvent EGG_PLOP = sound("block.sniffer_egg.plop");

    private static SnifferSide side = new SnifferSide();

    public static BlockTorchflower torchflower;
    public static BlockTorchflower.Potted pottedTorchflower;
    public static BlockTorchflowerCrop torchflowerCrop;
    public static BlockPitcherCrop pitcherCrop;
    public static BlockPitcherPlant pitcherPlant;
    public static BlockSnifferEgg snifferEgg;
    public static Item torchflowerSeeds;
    public static Item pitcherPod;
    public static Item torchflowerItem;
    public static Item pitcherPlantItem;
    public static Item eggItem;

    private SnifferContent() {
    }

    public static boolean enabled() {
        return ModConfig.sniffer.enabled;
    }

    private static SoundEvent sound(String name) {
        SoundEvent e = new SoundEvent(Content.id(name)).setRegistryName(Content.id(name));
        SOUNDS.add(e);
        return e;
    }

    static SnifferSide proxy() {
        return side;
    }

    public static void setSide(SnifferSide clientSide) {
        side = clientSide;
    }

    public static void preInit() {
        if (enabled()) {
            BlockOwnership.declare(RetroFutureTrailsAndTales.MOD_ID, "torchflower", "potted_torchflower", "torchflower_crop",
                    "pitcher_crop", "pitcher_plant", "sniffer_egg");
            LootTableList.register(EntitySniffer.DIGGING_LOOT);
        }
    }

    public static void init() {
        if (!enabled()) {
            return;
        }
        addToSeedList(EntityChicken.class, "field_184761_bD");
        addToSeedList(EntityParrot.class, "field_192016_bJ");
        beeFlowers();
    }

    // ------------------------------------------------------------------ registry events

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        if (!enabled()) {
            return;
        }
        torchflower = Content.block(event.getRegistry(), "torchflower", new BlockTorchflower(), null);
        pottedTorchflower = Content.block(event.getRegistry(), "potted_torchflower", new BlockTorchflower.Potted(), null);
        pottedTorchflower.setCreativeTab(null);
        torchflowerCrop = Content.block(event.getRegistry(), "torchflower_crop", new BlockTorchflowerCrop(), null);
        pitcherCrop = Content.block(event.getRegistry(), "pitcher_crop", new BlockPitcherCrop(), null);
        pitcherPlant = Content.block(event.getRegistry(), "pitcher_plant", new BlockPitcherPlant(), null);
        snifferEgg = Content.block(event.getRegistry(), "sniffer_egg", new BlockSnifferEgg(), null);
        // 1.20: the pitcher plant burns (ignitedByLava, flammable as tall flowers are).
        Blocks.FIRE.setFireInfo(torchflower, 60, 100);
        Blocks.FIRE.setFireInfo(pitcherPlant, 60, 100);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (!enabled()) {
            return;
        }
        torchflowerItem = Content.registerBlockItem(event.getRegistry(), torchflower);
        pitcherPlantItem = Content.registerBlockItem(event.getRegistry(), pitcherPlant);
        eggItem = Content.blockItem(event.getRegistry(), snifferEgg, new ItemBlock(snifferEgg) {
            @Override
            public EnumRarity getRarity(ItemStack stack) {
                return EnumRarity.UNCOMMON;
            }
        });
        torchflowerSeeds = Content.item(event.getRegistry(), "torchflower_seeds", new ItemSeeds(torchflowerCrop, Blocks.FARMLAND));
        pitcherPod = Content.item(event.getRegistry(), "pitcher_pod", new ItemSeeds(pitcherCrop, Blocks.FARMLAND));
        torchflowerCrop.link(torchflowerSeeds, torchflower);
        pitcherCrop.link(pitcherPod, pitcherPlantItem);
        pitcherPlant.link(pitcherPlantItem);
        pottedTorchflower.setPlant(torchflowerItem);

        // 1.20's composter chances.
        Content.COMPOST.add(0.3F, torchflowerSeeds);
        Content.COMPOST.add(0.3F, pitcherPod);
        Content.COMPOST.add(0.85F, torchflowerItem);
        Content.COMPOST.add(0.85F, pitcherPlantItem);
        suspiciousStew();
    }

    private static void suspiciousStew() {
        if (!Owners.present(Owners.VILLAGE_AND_PILLAGE) || torchflowerItem == null) {
            return;
        }
        try {
            Class.forName("com.canoestudio.villagerbackport.flora.StewEffects")
                    .getMethod("add", ItemStack.class, net.minecraft.potion.Potion.class, int.class)
                    .invoke(null, new ItemStack(torchflowerItem), net.minecraft.init.MobEffects.NIGHT_VISION, 100);
            torchflowerStew = true;
        } catch (NoSuchMethodException | ClassNotFoundException e) {
            RetroFutureTrailsAndTales.LOGGER.info("Village & Pillage has no StewEffects.add: torchflowers are not in its suspicious stew.");
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureTrailsAndTales.LOGGER.warn("Could not add the torchflower to suspicious stew.", e);
        }
    }

    public static boolean torchflowerStew;

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!enabled()) {
            return;
        }
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntitySniffer.class)
                .id(Content.id("sniffer"), SNIFFER_ID).name(RetroFutureTrailsAndTales.MOD_ID + ".sniffer")
                .tracker(80, 3, true).egg(8855049, 2468720).build());
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        if (!enabled()) {
            return;
        }
        ResourceLocation orange = Content.id("orange_dye_from_torchflower");
        event.getRegistry().register(new ShapelessOreRecipe(orange,
                new ItemStack(Items.DYE, 1, EnumDyeColor.ORANGE.getDyeDamage()), torchflowerItem).setRegistryName(orange));
        ResourceLocation cyan = Content.id("cyan_dye_from_pitcher_plant");
        event.getRegistry().register(new ShapelessOreRecipe(cyan,
                new ItemStack(Items.DYE, 2, EnumDyeColor.CYAN.getDyeDamage()), pitcherPlantItem).setRegistryName(cyan));
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (!enabled()) {
            return;
        }
        for (SoundEvent e : SOUNDS) {
            event.getRegistry().register(e);
        }
    }

    // ------------------------------------------------------------------ lookups

    public static boolean isDiggable(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.DIRT || block == Blocks.GRASS) {
            return true;
        }
        ResourceLocation id = block.getRegistryName();
        return id != null && FAMILY.contains(id.getNamespace()) && FAMILY_DIGGABLE.contains(id.getPath());
    }

    public static boolean isHatchBoost(IBlockState state) {
        ResourceLocation id = state.getBlock().getRegistryName();
        return id != null && FAMILY.contains(id.getNamespace()) && HATCH_BOOST.equals(id.getPath());
    }

    // ------------------------------------------------------------------ family hooks

    @SuppressWarnings("unchecked")
    private static void addToSeedList(Class<?> mob, String srgField) {
        try {
            Set<Item> items = (Set<Item>) ObfuscationReflectionHelper.getPrivateValue((Class<Object>) mob, null, srgField);
            items.add(torchflowerSeeds);
            items.add(pitcherPod);
        } catch (RuntimeException e) {
            RetroFutureTrailsAndTales.LOGGER.warn("Could not add torchflower seeds and pitcher pods to {}'s food.", mob.getSimpleName(), e);
        }
    }

    private static void beeFlowers() {
        if (!Owners.present(Owners.BUZZY_BEES)) {
            return;
        }
        try {
            Class<?> api = Class.forName("com.canoestudio.buzzybeesbackport.api.BeeFlowers");
            Predicate<IBlockState> flower = state -> state.getBlock() == torchflower || state.getBlock() == pitcherPlant;
            Predicate<ItemStack> item = stack -> !stack.isEmpty()
                    && (stack.getItem() == torchflowerItem || stack.getItem() == pitcherPlantItem);
            api.getMethod("addFlower", Predicate.class).invoke(null, flower);
            api.getMethod("addFlowerItem", Predicate.class).invoke(null, item);
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureTrailsAndTales.LOGGER.warn("Could not make torchflowers and pitcher plants flowers to bees.", e);
        }
        beeGrowsTorchflowers();
    }

    private static void beeGrowsTorchflowers() {
        try {
            Class<?> api = Class.forName("com.canoestudio.buzzybeesbackport.api.BeeFlowers");
            java.util.function.Function<IBlockState, IBlockState> grower =
                    state -> torchflowerCrop != null && state.getBlock() == torchflowerCrop ? torchflowerCrop.grown(state) : null;
            api.getMethod("addGrower", java.util.function.Function.class).invoke(null, grower);
            beesGrowCrops = true;
        } catch (NoSuchMethodException e) {
            RetroFutureTrailsAndTales.LOGGER.info("Buzzy Bees has no grower hook (older than its 1.20 crops change): bees do not grow torchflower crops.");
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureTrailsAndTales.LOGGER.warn("Could not let bees grow torchflower crops.", e);
        }
    }

    public static boolean beesGrowCrops;

    static void grantLittleSniffs(net.minecraft.entity.player.EntityPlayerMP player) {
        SnifferAdvancements.grantFeedSnifflet(player);
    }
}
