package com.canoestudio.retrofuturetrickytrials.palegarden;

import com.canoestudio.retrofuturecore.ownership.BlockOwnership;
import com.canoestudio.retrofuturecore.structure.JigsawPools;
import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.common.Owners;
import com.canoestudio.retrofuturetrickytrials.palegarden.wood.AxeStripping;
import com.canoestudio.retrofuturecore.wood.WoodKind;
import com.canoestudio.retrofuturecore.wood.WoodSet;
import com.canoestudio.retrofuturetrickytrials.palegarden.wood.SignTile;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

/**
 * Stream 12: the pale garden of 1.21.4.
 *
 * <ul>
 *   <li>The pale oak wood set ({@link WoodSet}, vanilla's wooden sounds as 1.21.4's {@code BlockSetType.PALE_OAK}
 *       has), pale oak leaves and sapling (2x2 only, {@link PaleOakTree}), the potted sapling, the boat and, with Wild
 *       Update, the chest boat ({@code boat.BoatContent}; RetroFutureCore's entities).</li>
 *   <li>Pale moss block (bone meal spreads a patch), pale moss carpet (side walls), pale hanging moss.</li>
 *   <li>Open and closed eyeblossoms and their pots, switching at dusk and dawn.</li>
 *   <li>The creaking heart. The creaking itself is stream 13; the heart reaches it by name only
 *       ({@link TileCreakingHeart}).</li>
 *   <li>The pale garden biome ({@link BiomePaleGarden}, placed by {@link PaleGardenLayer}); its trees and
 *       ground cover are all in {@link PaleGardenFeatures}, for other terrain to call.</li>
 * </ul>
 *
 * <p>Map colors are 1.21.4's, by 1.12.2's names: planks and stripped wood {@code QUARTZ}, bark {@code STONE},
 * leaves and sapling {@code METAL} (1.12.2's {@link MapColor#IRON}), pale moss {@code COLOR_LIGHT_GRAY}
 * ({@link MapColor#SILVER}), the creaking heart and open eyeblossom {@code COLOR_ORANGE}
 * ({@link MapColor#ADOBE}).
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class PaleGardenContent {

    public static final WoodKind PALE_OAK = new WoodKind(RetroFutureTrickyTrials.MOD_ID, "pale_oak", MapColor.QUARTZ, MapColor.STONE);

    public static final SoundType MOSS = Content.soundType("moss", 1.0F, 1.0F);
    public static final SoundType MOSS_CARPET = Content.soundType("moss_carpet", 1.0F, 1.0F);
    public static final SoundType CREAKING_HEART = Content.soundType("creaking_heart", 1.0F, 1.0F);
    public static final SoundEvent HEART_IDLE = Content.sound("block.creaking_heart.idle");
    public static final SoundEvent HANGING_MOSS_IDLE = Content.sound("block.pale_hanging_moss.idle");
    public static final SoundEvent EYEBLOSSOM_IDLE = Content.sound("block.eyeblossom.idle");
    public static final SoundEvent EYEBLOSSOM_OPEN = Content.sound("block.eyeblossom.open");
    public static final SoundEvent EYEBLOSSOM_OPEN_LONG = Content.sound("block.eyeblossom.open_long");
    public static final SoundEvent EYEBLOSSOM_CLOSE = Content.sound("block.eyeblossom.close");
    public static final SoundEvent EYEBLOSSOM_CLOSE_LONG = Content.sound("block.eyeblossom.close_long");

    /** Null when the stream is off. */
    public static WoodSet set;
    public static BlockPaleOakLeaves leaves;
    public static BlockPaleOakSapling sapling;
    public static BlockPotted pottedSapling;
    public static BlockPaleMoss mossBlock;
    public static BlockPaleMossCarpet mossCarpet;
    public static BlockPaleHangingMoss hangingMoss;
    public static BlockEyeblossom openEyeblossom;
    public static BlockEyeblossom closedEyeblossom;
    public static BlockEyeblossom.Potted pottedOpenEyeblossom;
    public static BlockEyeblossom.Potted pottedClosedEyeblossom;
    public static BlockCreakingHeart creakingHeart;
    /** Null when the stream is off or the biome is switched off. */
    public static BiomePaleGarden biome;

    private PaleGardenContent() {
    }

    public static boolean enabled() {
        return ModConfig.paleGarden.enabled;
    }

    /** Init: compost chances to Village &amp; Pillage's composter. */
    public static void init() {
        if (enabled()) {
            Compost.init();
            suspiciousStew();
            // 26.3's pale_oak_checked, which Game Drops Backport's camps grow in their jigsaw pools: the worldgen pale oak
            // (with pale moss), where a pale oak sapling would survive. Registered at init, after the camps' preInit
            // fallback (which grows a sapling), so this one is used.
            JigsawPools.feature("minecraft:pale_oak_checked", (world, pos, random, feature) -> {
                if (sapling != null && sapling.canPlaceBlockAt(world, pos)) {
                    PaleGardenFeatures.tree(world, random, pos, PaleGardenFeatures.TreeKind.PALE_OAK);
                }
            });
            // The configured trees by name, which data packs' pools and /place feature use: no sapling check, as today.
            JigsawPools.feature("minecraft:pale_oak", (world, pos, random, feature) ->
                    PaleGardenFeatures.tree(world, random, pos, PaleGardenFeatures.TreeKind.PALE_OAK));
            JigsawPools.feature("minecraft:pale_oak_creaking", (world, pos, random, feature) ->
                    PaleGardenFeatures.tree(world, random, pos, PaleGardenFeatures.TreeKind.CREAKING));
        }
    }

    /** True once Village &amp; Pillage took the eyeblossoms into its suspicious stew, for the self-test. */
    public static boolean eyeblossomStew;

    /**
     * 1.21.4's eyeblossoms in suspicious stew ({@code EyeblossomBlock.Type}): open, Blindness for 11 seconds; closed,
     * Nausea for 7. Suspicious stew is Village &amp; Pillage's, through its {@code StewEffects.add} (no compile
     * dependency); without it there is none.
     */
    private static void suspiciousStew() {
        if (!Owners.present(Owners.VILLAGE_AND_PILLAGE) || openEyeblossom == null || closedEyeblossom == null) {
            return;
        }
        try {
            java.lang.reflect.Method add = Class.forName("com.canoestudio.retrofuturevillageandpillage.flora.StewEffects")
                    .getMethod("add", ItemStack.class, net.minecraft.potion.Potion.class, int.class);
            add.invoke(null, new ItemStack(openEyeblossom), net.minecraft.init.MobEffects.BLINDNESS, 220);
            add.invoke(null, new ItemStack(closedEyeblossom), net.minecraft.init.MobEffects.NAUSEA, 140);
            eyeblossomStew = true;
        } catch (NoSuchMethodException | ClassNotFoundException e) {
            RetroFutureTrickyTrials.LOGGER.info("Village & Pillage has no StewEffects.add: eyeblossoms are not in its suspicious stew.");
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.warn("Could not add the eyeblossoms to suspicious stew.", e);
        }
    }

    /** Pre-init: this mod ships these first (1.21.4), so it owns them in RetroFutureCore's table. */
    public static void preInit() {
        if (enabled()) {
            PaleGardenLayer.register();
            BlockOwnership.declare(RetroFutureTrickyTrials.MODULE_ID, "pale_oak_log", "pale_oak_wood", "stripped_pale_oak_log",
                    "stripped_pale_oak_wood", "pale_oak_planks", "pale_oak_stairs", "pale_oak_slab", "pale_oak_double_slab",
                    "pale_oak_fence", "pale_oak_fence_gate", "pale_oak_door", "pale_oak_trapdoor", "pale_oak_pressure_plate",
                    "pale_oak_button", "pale_oak_sign", "pale_oak_wall_sign", "pale_oak_leaves", "pale_oak_sapling",
                    "potted_pale_oak_sapling", "pale_moss_block", "pale_moss_carpet", "pale_hanging_moss",
                    "open_eyeblossom", "closed_eyeblossom", "potted_open_eyeblossom", "potted_closed_eyeblossom",
                    "creaking_heart");
        }
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        if (!enabled()) {
            return;
        }
        set = WoodSet.tree(PALE_OAK).waterloggable().sign(SignTile.class, SignTile::new).build(Content.WOOD);
        set.registerBlocks(event.getRegistry());
        leaves = Content.block(event.getRegistry(), "pale_oak_leaves", new BlockPaleOakLeaves(), "hoe");
        Content.ignoreProperties(leaves, BlockPaleOakLeaves.CHECK_DECAY, BlockPaleOakLeaves.DECAYABLE);
        sapling = Content.block(event.getRegistry(), "pale_oak_sapling", new BlockPaleOakSapling(), null);
        Content.ignoreProperties(sapling, BlockPaleOakSapling.STAGE);
        pottedSapling = Content.block(event.getRegistry(), "potted_pale_oak_sapling", new BlockPotted(), null);
        pottedSapling.setCreativeTab(null);

        mossBlock = Content.block(event.getRegistry(), "pale_moss_block", new BlockPaleMoss(), "hoe");
        mossCarpet = Content.block(event.getRegistry(), "pale_moss_carpet", new BlockPaleMossCarpet(), "hoe");
        Content.multipart(mossCarpet);
        hangingMoss = Content.block(event.getRegistry(), "pale_hanging_moss", new BlockPaleHangingMoss(), "hoe");

        openEyeblossom = Content.block(event.getRegistry(), "open_eyeblossom", new BlockEyeblossom(true), null);
        closedEyeblossom = Content.block(event.getRegistry(), "closed_eyeblossom", new BlockEyeblossom(false), null);
        pottedOpenEyeblossom = Content.block(event.getRegistry(), "potted_open_eyeblossom", new BlockEyeblossom.Potted(true), null);
        pottedClosedEyeblossom = Content.block(event.getRegistry(), "potted_closed_eyeblossom", new BlockEyeblossom.Potted(false), null);
        pottedOpenEyeblossom.setCreativeTab(null);
        pottedClosedEyeblossom.setCreativeTab(null);

        creakingHeart = Content.block(event.getRegistry(), "creaking_heart", new BlockCreakingHeart(), null);
        GameRegistry.registerTileEntity(TileCreakingHeart.class, Content.id("creaking_heart"));

        // 1.21.4: leaves 30/60 as all leaves; moss blocks, carpet and hanging moss burn as vanilla's moss
        // (Blocks' FireBlock table: moss 5/100, moss carpet 5/100, hanging moss 5/100); eyeblossoms 60/100.
        Blocks.FIRE.setFireInfo(leaves, 30, 60);
        Blocks.FIRE.setFireInfo(mossBlock, 5, 100);
        Blocks.FIRE.setFireInfo(mossCarpet, 5, 100);
        Blocks.FIRE.setFireInfo(hangingMoss, 5, 100);
        Blocks.FIRE.setFireInfo(openEyeblossom, 60, 100);
        Blocks.FIRE.setFireInfo(closedEyeblossom, 60, 100);
        AxeStripping.add(set.stripping());
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (!enabled()) {
            return;
        }
        set.registerItems(event.getRegistry());
        Item leavesItem = Content.registerBlockItem(event.getRegistry(), leaves);
        Item saplingItem = Content.blockItem(event.getRegistry(), sapling, new ItemBlock(sapling) {
            @Override
            public int getItemBurnTime(ItemStack stack) {
                return 100;
            }
        });
        leaves.setSapling(saplingItem);
        pottedSapling.setPlant(saplingItem);
        Item moss = Content.registerBlockItem(event.getRegistry(), mossBlock);
        // Not fuel: 1.21's fuel table burns wool carpets only.
        Item carpet = Content.registerBlockItem(event.getRegistry(), mossCarpet);
        Item hanging = Content.registerBlockItem(event.getRegistry(), hangingMoss);
        Item open = Content.registerBlockItem(event.getRegistry(), openEyeblossom);
        Item closed = Content.registerBlockItem(event.getRegistry(), closedEyeblossom);
        pottedOpenEyeblossom.setPlant(open);
        pottedClosedEyeblossom.setPlant(closed);
        Content.registerBlockItem(event.getRegistry(), creakingHeart);
        // Vanilla lists it next to the spawner, which no 1.19.2 tab holds, so Core's table gives it none: Decorations.
        com.canoestudio.retrofuturecore.creative.CreativePlacement.place(creakingHeart, net.minecraft.creativetab.CreativeTabs.DECORATIONS);

        OreDictionary.registerOre("treeLeaves", leaves);
        OreDictionary.registerOre("treeSapling", sapling);
        Compost.add(0.3F, leavesItem, saplingItem, carpet, hanging);
        Compost.add(0.65F, moss, open, closed);
    }

    // Normal priority, as the family's other wood sets: at LOW, Quark's any-planks trapdoor recipe (registered
    // earlier) matched the pale oak trapdoor's grid first.
    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        if (!enabled()) {
            return;
        }
        set.registerRecipes(event.getRegistry());
        // 1.21.4: two pale moss blocks make three carpets; an open eyeblossom one orange dye, a closed one gray.
        shaped(event, "pale_moss_carpet", new ItemStack(mossCarpet, 3), "##", '#', mossBlock);
        shapeless(event, "orange_dye_from_open_eyeblossom", new ItemStack(Items.DYE, 1, EnumDyeColor.ORANGE.getDyeDamage()), openEyeblossom);
        shapeless(event, "gray_dye_from_closed_eyeblossom", new ItemStack(Items.DYE, 1, EnumDyeColor.GRAY.getDyeDamage()), closedEyeblossom);
        // The creaking heart: a block of resin between two pale oak logs. Resin is stream 14's, found by name.
        Item resinBlock = Owners.ours("resin_block");
        if (resinBlock != null) {
            shaped(event, "creaking_heart", new ItemStack(creakingHeart), " L ", " R ", " L ", 'L', set.log, 'R', resinBlock);
        }
    }

    private static void shaped(RegistryEvent.Register<IRecipe> event, String name, ItemStack out, Object... recipe) {
        ResourceLocation id = Content.id(name);
        event.getRegistry().register(new ShapedOreRecipe(id, out, recipe).setRegistryName(id));
    }

    private static void shapeless(RegistryEvent.Register<IRecipe> event, String name, ItemStack out, Object... recipe) {
        ResourceLocation id = Content.id(name);
        event.getRegistry().register(new ShapelessOreRecipe(id, out, recipe).setRegistryName(id));
    }

    @SubscribeEvent
    public static void registerBiomes(RegistryEvent.Register<Biome> event) {
        if (!enabled() || !ModConfig.paleGarden.generateBiome) {
            return;
        }
        biome = new BiomePaleGarden();
        biome.setRegistryName(Content.id("pale_garden"));
        event.getRegistry().register(biome);
        BiomePaleGarden.addTypes(biome);
        // A pale garden is a dark forest's kind of ground: RTG's roofed forest.
        rtgTerrain(biome, "ROOFED_FOREST");
    }

    /**
     * Realistic Terrain Generation builds only biomes registered with it, and makes any other one plains. Backport
     * Core's {@code RtgBiomes} (1.4.5) registers this biome on the terrain of the vanilla biome named here; reached by
     * name, so with an older Core the biome simply stays RTG's patch biome in RTG worlds.
     */
    private static void rtgTerrain(Biome biome, String template) {
        try {
            Class.forName("com.canoestudio.retrofuturecore.terrain.RtgBiomes").getMethod("register", Biome.class, String.class)
                    .invoke(null, biome, template);
        } catch (ReflectiveOperationException | LinkageError e) {
            // A RetroFutureCore without RtgBiomes.
        }
    }
}