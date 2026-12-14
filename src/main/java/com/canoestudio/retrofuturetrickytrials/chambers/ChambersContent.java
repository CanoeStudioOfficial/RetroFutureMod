package com.canoestudio.retrofuturetrickytrials.chambers;

import com.canoestudio.retrofuturecore.locate.StructureLocate;
import com.canoestudio.retrofuturecore.structure.JigsawPools;
import com.canoestudio.retrofuturecore.structure.ModernPalette;
import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturecore.structure.TerrainAdaptation;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;
import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.common.ItemTrigger;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class ChambersContent {

    public static final ItemTrigger ENTERED = new ItemTrigger(Content.id("entered_trial_chambers"));

    static final String[][] FALLBACKS = {
            {"minecraft:barrel", "minecraft:chest"},
            {"minecraft:decorated_pot", "minecraft:air"},
            {"minecraft:candle", "minecraft:air"},
            {"minecraft:red_candle", "minecraft:air"},
            {"minecraft:cobbled_deepslate", "minecraft:cobblestone"},
            {"minecraft:moss_block", "minecraft:mossy_cobblestone"},
            {"minecraft:moss_carpet", "minecraft:air"},
            {"minecraft:pointed_dripstone", "minecraft:air"},
            {"minecraft:powder_snow", "minecraft:snow_block"},
            {"minecraft:iron_chain", "minecraft:air"},
            {"minecraft:mangrove_leaves", "minecraft:oak_leaves"},
            {"minecraft:mangrove_log", "minecraft:oak_log"},
            {"minecraft:mangrove_wood", "minecraft:oak_wood"},
            {"minecraft:mangrove_roots", "minecraft:air"},
            {"minecraft:muddy_mangrove_roots", "minecraft:dirt"},
            {"minecraft:mud", "minecraft:dirt"},
    };

    private ChambersContent() {
    }

    public static boolean enabled() {
        return ModConfig.chambers.enabled;
    }

    public static boolean generates() {
        return enabled();
    }

    public static void preInit() {
        ExplorerMap.preInit();
        if (!enabled()) {
            return;
        }
        JigsawPools.source(RetroFutureTrickyTrials.MOD_ID);
        ModernPalette.source(RetroFutureTrickyTrials.MOD_ID);
        ChamberLoot.preInit();
        // Stand-ins only where nothing installed provides the block (its owner's is always used when present):
        // otherwise the terrain's block would stay where the template has one of these.
        for (String[] f : FALLBACKS) {
            ModernPalette.fallback(f[0], f[1]);
        }
        // Floor and ceiling buttons and levers in every facing (Core's table knows them facing north only).
        FaceAttached.register();
        ENTERED.register();
    }

    public static void init() {
        if (!enabled()) {
            return;
        }
        MapGenStructureIO.registerStructure(TrialChambersStructure.Start.class, TrialChambersStructure.SAVE_NAME);
        MapGenStructureIO.registerStructureComponent(ChamberPiece.class, "TTB_TrialChambersPiece");
        ScatteredStructure.register(Structures.TRIAL_CHAMBERS,
                // Never in superflat (Core gates it too; a 1.12 preset has no option for trial chambers).
                world -> generates() && world.provider.getDimension() == 0 && FlatWorlds.structure(world, Structures.TRIAL_CHAMBERS)
                        ? new TrialChambersStructure() : null);
        StructureLocate.scattered("minecraft:trial_chambers", Structures.TRIAL_CHAMBERS, null, "minecraft:trial_chambers");
        ExplorerMap.init();
        // 1.21's terrain_adaptation: encapsulate. A terrain that adapts to structures does it in its own noise.
        TerrainAdaptation.register(Structures.TRIAL_CHAMBERS, TerrainAdaptation.Kind.ENCAPSULATE, (world, cx, cz, out) -> {
            ScatteredStructure s = ScatteredStructure.of(world, Structures.TRIAL_CHAMBERS);
            if (s instanceof TrialChambersStructure) {
                ((TrialChambersStructure) s).startsNear(world, cx, cz, out);
            }
        });
        // 1.21 encapsulate, which neither 1.12.2's terrain nor Caves & Cliffs' 1.18 terrain does: ChamberShell.
        // Forge posts ReplaceBiomeBlocks on the main bus, not the terrain one.
        MinecraftForge.EVENT_BUS.register(new ChamberShell.PrimerShell());
        MinecraftForge.EVENT_BUS.register(new ChamberLoot());
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    public static boolean insidePiece(World world, BlockPos pos) {
        ScatteredStructure s = ScatteredStructure.of(world, Structures.TRIAL_CHAMBERS);
        return s != null && s.isInsideStructure(pos);
    }

    public static final class Events {
        @SubscribeEvent
        public void potentialSpawns(WorldEvent.PotentialSpawns event) {
            World world = event.getWorld();
            if (!world.isRemote && world.provider.getDimension() == 0 && !event.getList().isEmpty() && insidePiece(world, event.getPos())) {
                event.getList().clear();
            }
        }

        @SubscribeEvent
        public void playerTick(TickEvent.PlayerTickEvent event) {
            EntityPlayer player = event.player;
            if (event.phase != TickEvent.Phase.END || !(player instanceof EntityPlayerMP) || player.ticksExisted % 20 != 0
                    || player.world.provider.getDimension() != 0) {
                return;
            }
            if (insidePiece(player.world, new BlockPos(player))) {
                ENTERED.trigger((EntityPlayerMP) player, ItemStack.EMPTY);
            }
        }
    }
}
