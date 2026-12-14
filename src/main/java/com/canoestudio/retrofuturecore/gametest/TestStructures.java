package com.canoestudio.retrofuturecore.gametest;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.structure.ModernTemplate;
import com.canoestudio.retrofuturecore.structure.TemplatePlacement;
import com.canoestudio.retrofuturecore.structure.WorldFiles;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.structure.template.Template;
import net.minecraft.world.gen.structure.template.TemplateManager;

import javax.annotation.Nullable;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public final class TestStructures {

    private TestStructures() {
    }

    @Nullable
    public static ModernTemplate get(ResourceLocation structure) {
        File file = WorldFiles.template(structure);
        if (file != null) {
            // Read fresh each time: Save Structure may have just written it.
            try (InputStream in = new FileInputStream(file)) {
                return ModernTemplate.read(structure, CompressedStreamTools.readCompressed(in));
            } catch (Exception e) {
                RetroFutureCore.LOGGER.error("Could not read structure file {}.", file, e);
                return null;
            }
        }
        ModernTemplate t = ModernTemplate.load(structure);
        BlockPos size = t.size();
        return size.getX() <= 0 || size.getY() <= 0 || size.getZ() <= 0 ? null : t;
    }

    @Nullable
    public static BlockPos size(WorldServer world, ResourceLocation testId) {
        GameTestInstance test = GameTestRegistry.get(testId);
        ModernTemplate t = test == null ? null : get(test.structure());
        return t == null ? null : t.size();
    }

    public static void place(WorldServer world, ModernTemplate template, BlockPos startCorner, Rotation rotation, boolean ignoreEntities) {
        template.place(world, startCorner, TemplatePlacement.of(rotation, net.minecraft.util.Mirror.NONE)
                .entities(!ignoreEntities).keepWater(false).keepJigsaws(true));
    }

    public static boolean save(WorldServer world, ResourceLocation id, BlockPos pos, BlockPos size, boolean ignoreEntities) {
        MinecraftServer server = world.getMinecraftServer();
        TemplateManager manager = world.getStructureTemplateManager();
        Template t = manager.getTemplate(server, id);
        t.takeBlocksFromWorld(world, pos, size, !ignoreEntities, null);
        t.setAuthor("");
        return manager.writeTemplate(server, id);
    }

    @Nullable
    public static File export(WorldServer world, ResourceLocation id) {
        File from = WorldFiles.template(id);
        if (from == null) {
            return null;
        }
        try (InputStream in = new FileInputStream(from)) {
            NBTTagCompound tag = CompressedStreamTools.readCompressed(in);
            File base = world.getMinecraftServer() == null ? new File(".") : world.getMinecraftServer().getDataDirectory();
            File out = new File(base, "gametest/" + id.getNamespace() + "/structure/" + id.getPath() + ".snbt");
            File parent = out.getParentFile();
            if (!parent.isDirectory() && !parent.mkdirs()) {
                return null;
            }
            Files.write(out.toPath(), tag.toString().getBytes(StandardCharsets.UTF_8));
            return out;
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Could not export structure {}.", id, e);
            return null;
        }
    }
}
