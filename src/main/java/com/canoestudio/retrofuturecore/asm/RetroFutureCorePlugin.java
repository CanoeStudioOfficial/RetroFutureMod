package com.canoestudio.retrofuturecore.asm;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

import javax.annotation.Nullable;
import java.util.Map;

@IFMLLoadingPlugin.Name("RetroFutureCore")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.TransformerExclusions("com.canoestudio.retrofuturecore.asm.")
@IFMLLoadingPlugin.SortingIndex(1500)
public final class RetroFutureCorePlugin implements IFMLLoadingPlugin {

    public RetroFutureCorePlugin() {
        // P127: before any coremod queues its mixin configs.
        LightTakeover.early();
    }

    static final String[] TRANSFORMERS = {
            WaterTravelTransformer.class.getName(),
            PlayerSprintTransformer.class.getName(),
            BipedAnglesTransformer.class.getName(),
            PlayerRotationsTransformer.class.getName(),
            CameraHeightTransformer.class.getName(),
            PostEffectsTransformer.class.getName(),
            ItemModelsTransformer.class.getName(),
            EquippablesTransformer.class.getName(),
            CoreShadersTransformer.class.getName(),
            CameraTerrainTransformer.class.getName(),
            TitlePanoramaTransformer.class.getName(),
            DebugKeysTransformer.class.getName(),
            BiomeSearchTransformer.class.getName(),
            VillageBiomeTransformer.class.getName(),
            LayerRulesTransformer.class.getName(),
            ScreenPatchesTransformer.class.getName(),
            ChunkRebuildsTransformer.class.getName(),
            WaterloggableTransformer.class.getName(),
            BuiltinWaterTransformer.class.getName(),
            ActiniumWaterTransformer.class.getName(),
            ExtendedFluidStatesTransformer.class.getName(),
            FluidDisplaceTransformer.class.getName(),
            FluidReadsTransformer.class.getName(),
            QuarkCandlesTransformer.class.getName(),
            OtgWorldTypeTransformer.class.getName(),
            SeaSerpentWaterTransformer.class.getName(),
            MenuFramerateTransformer.class.getName(),
            SlotHighlightTransformer.class.getName(),
            InventoryPreviewTransformer.class.getName(),
            SunriseTransformer.class.getName(),
            CloudTimeTransformer.class.getName(),
            CloudDistanceTransformer.class.getName(),
            WeatherRadiusTransformer.class.getName(),
            ChunkFadeTransformer.class.getName(),
            TitleLogoTransformer.class.getName(),
            StartScreenTransformer.class.getName(),
            DebugBindsTransformer.class.getName(),
            MenuBackgroundTransformer.class.getName(),
            EyeHeightTransformer.class.getName(),
            MapIconTransformer.class.getName(),
            PaneTorchTransformer.class.getName(),
            SpawnListSwitchTransformer.class.getName(),
            GroundSpawnTransformer.class.getName(),
            WorldGenSpawnRoomTransformer.class.getName(),
            SpawnPrecheckTransformer.class.getName(),
            TickTransformer.class.getName(),
            JukeboxSignalTransformer.class.getName(),
            FullscreenTransformer.class.getName(),
            BiomeColorTransformer.class.getName(),
            BiomeBlendTransformer.class.getName(),
            SmoothWaterTransformer.class.getName(),
            OptiFineBiomeBlendTransformer.class.getName(),
            OptiFinePacksTransformer.class.getName(),
            MapFacingTransformer.class.getName(),
            ModListLogoTransformer.class.getName(),
            SimulationTransformer.class.getName(),
            TickListGuardTransformer.class.getName(),
            PackWorldsTransformer.class.getName(),
            PackLootTablesTransformer.class.getName(),
            EntityBoxTransformer.class.getName(),
            CreatorModTransformer.class.getName(),
            PackAdvancementsTransformer.class.getName(),
            AdvancementVisibilityTransformer.class.getName(),
            RecipeOrderTransformer.class.getName(),
            WorldRecipeBookTransformer.class.getName(),
            CreativeTabsTransformer.class.getName(),
            NotificationTimeTransformer.class.getName(),
            QuitShortcutsTransformer.class.getName(),
            SoundDeviceTransformer.class.getName(),
            UnopenedSoundTransformer.class.getName(),
            JourneyMapMarkersTransformer.class.getName(),
            JourneyMapFacesTransformer.class.getName(),
            MoBendsPosesTransformer.class.getName(),
            LightmapTransformer.class.getName(),
            RecipeToastTransformer.class.getName(),
            RenderChunkMoveTransformer.class.getName(),
            ChunkSearchTransformer.class.getName(),
            OptiFineQueueTransformer.class.getName(),
            DistortionTransformer.class.getName(),
            LookVersionsTransformer.class.getName(),
            SilentSoundsTransformer.class.getName(),
            RelativeTeleportTransformer.class.getName(),
            InsideBlocksTransformer.class.getName(),
            ElytraLookUpTransformer.class.getName(),
            GameEventSourcesTransformer.class.getName(),
            WideBiomesTransformer.class.getName(),
            PistonTransformer.class.getName(),
            SleepTransformer.class.getName(),
            CursorShapesTransformer.class.getName(),
            CrashReportTransformer.class.getName(),
            GameRuleNamesTransformer.class.getName(),
            TileIdsTransformer.class.getName(),
            StructureSaveTransformer.class.getName(),
            WorldLoadWaitTransformer.class.getName(),
            ArrowShapesTransformer.class.getName(),
            AttributesTransformer.class.getName(),
            SpawnEggAliasTransformer.class.getName(),
            ItemMyHoldTransformer.class.getName(),
            TextureEdgeTransformer.class.getName(),
            WaterTintTransformer.class.getName(),
            AtlasPaddingTransformer.class.getName(),
            SubscriberOrderTransformer.class.getName(),
            ItemBlockTransformer.class.getName(),
            LightEngineTransformer.class.getName(),
            PhosphorOffTransformer.class.getName(),
            LightShapesTransformer.class.getName(),
            FeatureGateTransformer.class.getName(),
            TabCompleteTransformer.class.getName(),
            DefaultSkinTransformer.class.getName(),
            FbpPlaceLightTransformer.class.getName(),
            InfiniteEffectsTransformer.class.getName(),
            AttachToFullBlocksTransformer.class.getName(),
            EnchantmentsTransformer.class.getName(),
            StructureGateTransformer.class.getName(),
            ScoreDrawTransformer.class.getName(),
            ScoreNamesTransformer.class.getName(),
            ModernStatsTransformer.class.getName(),
            WaterFloorPathTransformer.class.getName(),
            CalmWaterTransformer.class.getName(),
            GolemFightTransformer.class.getName(),
            DoorPathTransformer.class.getName(),
            NativeTriggersTransformer.class.getName(),
            ThrowableTransformer.class.getName(),
            HangingTransformer.class.getName(),
            OffAdvancementsTransformer.class.getName(),
            JoinTransformer.class.getName(),
            SoundLevelsTransformer.class.getName(),
            SafeWeakMapsTransformer.class.getName(),
    };

    @Override
    public String[] getASMTransformerClass() {
        return TRANSFORMERS.clone();
    }

    @Nullable
    @Override
    public String getModContainerClass() {
        return null;
    }

    @Nullable
    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
        // Nothing here touches FMLCommonHandler: its class makes Forge's EventBus, and loading EventBus before mixins
        // are prepared breaks mods with a mixin on it (Aqua Acrobatics: "MixinTargetAlreadyLoadedException", the
        // game never starts). The crash report section is registered in the mod's constructor.
        // P65B on Cleanroom: after every transformer, Bloodmoon's included (EntityRenderer loads before mods are built).
        BloodmoonLightmapTransformer.registerEarly();
    }

    @Nullable
    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
