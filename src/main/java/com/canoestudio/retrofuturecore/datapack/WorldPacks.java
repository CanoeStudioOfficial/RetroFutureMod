package com.canoestudio.retrofuturecore.datapack;

import com.canoestudio.retrofuturecore.recipe.WorldRecipes;
import com.canoestudio.retrofuturecore.tag.WorldTags;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.FMLCommonHandler;

import javax.annotation.Nullable;

/**
 * Phase 9: when a world's own data packs' recipes and tags are read, as today's game does: when the world loads,
 * on {@code /reload}, and when {@code /datapack enable|disable} switches a world pack. Each load goes to the clients
 * that have Core ({@link WorldPackSync}). Needs {@code dataPacks.enabled}.
 *
 * @since 1.9.0
 */
public final class WorldPacks {

    /** The drop-in packs were scanned for a world's own choice of them. */
    private static boolean scannedForWorld;

    private WorldPacks() {
    }

    /**
     * Before the world loads, so it reaches the first chunks (since 1.9.0): the world's own choice of drop-in packs is
     * in force ({@link PackRepository#enterWorld}), its packs' structures join world generation, and its tags,
     * enchantment values and registries are read. Recipes follow in {@link #serverStarting}.
     */
    public static void serverAboutToStart(MinecraftServer server) {
        // The server names its folder; Forge knows none before the first world is there.
        java.io.File world = server.getActiveAnvilConverter().getFile(server.getFolderName(), "datapacks").getParentFile();
        // Until the server has started (serverStarted): the packs' folders are read once for all that follows.
        PackFolders.begin(world);
        if (!PackRepository.active()) {
            PackRepository.enterWorld(world);
            // Nothing is read, but what the world's save already holds stays registered.
            enterEntries(world);
            return;
        }
        PackRepository.enterWorld(world);
        boolean chooses = PackRepository.worldChoosesGlobal();
        if (chooses || scannedForWorld) {
            com.canoestudio.retrofuturecore.tag.Tags.reload();
        }
        scannedForWorld = chooses;
        java.util.List<PackRepository.Pack> packs = PackRepository.worldPacks();
        com.canoestudio.retrofuturecore.structure.DataPacks.worldOpened(packs);
        enterEntries(world);
        if (!chooses && packs.isEmpty()) {
            com.canoestudio.retrofuturecore.enchantment.ModernEnchantments.load(true);
            com.canoestudio.retrofuturecore.structure.DataStructures.loadForWorld();
            return;
        }
        com.canoestudio.retrofuturecore.RetroFutureCore.LOGGER.info("Data packs of this world: {}; drop-in packs on: {}.", packs,
                PackRepository.enabledGlobalPacks());
        WorldTags.load();
        com.canoestudio.retrofuturecore.tag.PackTagOres.load();
        com.canoestudio.retrofuturecore.structure.DataStructures.loadForWorld();
        com.canoestudio.retrofuturecore.enchantment.ModernEnchantments.load(true);
        com.canoestudio.retrofuturecore.datapack.registry.DataRegistries.worldOpened(world);
    }

    /** The registry entries the world's packs need, and those its save already has ({@link WorldEntries}). */
    private static void enterEntries(java.io.File world) {
        WorldEntries.closed();
        try {
            com.canoestudio.retrofuturecore.worldgen.pack.host.PackWorlds.worldOpened(world,
                    net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance());
        } catch (RuntimeException e) {
            com.canoestudio.retrofuturecore.RetroFutureCore.LOGGER.error("This world's data packs' dimensions could not be read; it is generated without them.", e);
        }
        try {
            com.canoestudio.retrofuturecore.enchantment.ModernEnchantments.worldOpened(world);
            com.canoestudio.retrofuturecore.supply.SuppliedBlocks.worldOpened(world, PackRepository.active());
        } catch (RuntimeException e) {
            com.canoestudio.retrofuturecore.RetroFutureCore.LOGGER.error("This world's data packs' enchantments and blocks could not all be registered.", e);
        }
    }

    /** Server starting: the world's packs' tags, then recipes (recipes read tags). */
    public static void serverStarting(MinecraftServer server) {
        load(server);
    }

    /** The server has started, the packs' functions too. */
    public static void serverStarted() {
        PackFolders.end();
    }

    /** {@code /reload}, or a world pack switched on or off. */
    public static void reload(@Nullable MinecraftServer server) {
        load(server == null ? FMLCommonHandler.instance().getMinecraftServerInstance() : server);
        com.canoestudio.retrofuturecore.loot.LootModifiers.reload();
        com.canoestudio.retrofuturecore.structure.DataPacks.reloadTemplates(PackRepository.worldPacks());
    }

    private static void load(@Nullable MinecraftServer server) {
        PackFolders.<RuntimeException>once(() -> loadAll(server));
    }

    private static void loadAll(@Nullable MinecraftServer server) {
        if (!PackRepository.active()) {
            WorldTags.clear();
            com.canoestudio.retrofuturecore.tag.PackTagOres.load();
            WorldRecipes.unload(server);
            return;
        }
        WorldTags.load();
        com.canoestudio.retrofuturecore.tag.PackTagOres.load();
        WorldRecipes.load(server);
        if (server != null && !server.isDedicatedServer() && FMLCommonHandler.instance().getSide().isClient()) {
            // A local game's client shares the registry: its recipe book table is rebuilt on the client thread.
            // Recipe ids may have moved, so it takes over what the server's books know (copied here, on the server thread).
            java.util.Map<java.util.UUID, net.minecraft.stats.RecipeBook> books = new java.util.HashMap<java.util.UUID, net.minecraft.stats.RecipeBook>();
            if (server.getPlayerList() != null) {
                for (net.minecraft.entity.player.EntityPlayerMP p : server.getPlayerList().getPlayers()) {
                    net.minecraft.stats.RecipeBook copy = new net.minecraft.stats.RecipeBook();
                    copy.copyFrom(p.getRecipeBook());
                    books.put(p.getUniqueID(), copy);
                }
            }
            com.canoestudio.retrofuturecore.datapack.client.WorldPackSyncClient.rebuildLater(books);
        }
        WorldPackSync.loaded(server);
        PackResources.loaded(server);
    }

    /** Server stopped: the world's recipes and tags go, so the next world in this game does not see them. */
    public static void serverStopped() {
        PackFolders.clear();
        try {
            WorldRecipes.unload(null);
        } catch (RuntimeException e) {
            // Never stop a server from stopping.
            com.canoestudio.retrofuturecore.RetroFutureCore.LOGGER.error("World data pack recipes could not be taken out.", e);
        }
        WorldTags.clear();
        WorldPackSync.serverStopped();
        PackResources.closed();
        WorldEntries.closed();
        com.canoestudio.retrofuturecore.enchantment.ModernEnchantments.worldClosed();
        com.canoestudio.retrofuturecore.supply.SuppliedBlocks.worldClosed();
        com.canoestudio.retrofuturecore.worldgen.pack.host.PackWorlds.closed();
        try {
            com.canoestudio.retrofuturecore.structure.DataPacks.worldOpened(null);
            PackRepository.enterWorld(null);
            if (scannedForWorld) {
                scannedForWorld = false;
                com.canoestudio.retrofuturecore.tag.Tags.reload();
            }
            com.canoestudio.retrofuturecore.tag.PackTagOres.restore();
            com.canoestudio.retrofuturecore.datapack.registry.DataRegistries.worldClosed();
            com.canoestudio.retrofuturecore.structure.DataStructures.loadForWorld();
            com.canoestudio.retrofuturecore.enchantment.ModernEnchantments.load(false);
            com.canoestudio.retrofuturecore.loot.LootModifiers.reload();
        } catch (RuntimeException e) {
            com.canoestudio.retrofuturecore.RetroFutureCore.LOGGER.error("The closed world's data packs could not be taken out.", e);
        }
    }
}
