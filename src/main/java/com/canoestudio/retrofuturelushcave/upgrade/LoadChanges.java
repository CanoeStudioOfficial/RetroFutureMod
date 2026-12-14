package com.canoestudio.retrofuturelushcave.upgrade;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.storage.WorldInfo;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class LoadChanges {

    public interface Source {
        @Nullable
        String change(File worldDir, WorldInfo info);
    }

    public static final String FILE = RetroFutureLushCave.MOD_ID + "_loadwarning.dat";
    public static final String UPGRADE = "gui.retrofuturelushcave.loadwarning.upgrade";

    private static final List<Source> SOURCES = new CopyOnWriteArrayList<Source>();
    private static final Set<String> FAILED = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());

    private LoadChanges() {
    }

    public static void register(Source source) {
        SOURCES.add(source);
    }

    public static List<String> describe(File dir, WorldInfo info) {
        List<String> keys = new ArrayList<String>();
        if (AutoUpgrade.check(dir, info) == AutoUpgrade.Result.UPGRADING) {
            keys.add(UPGRADE);
        }
        for (Source s : SOURCES) {
            try {
                String key = s.change(dir, info);
                if (key != null && !keys.contains(key)) {
                    keys.add(key);
                }
            } catch (RuntimeException e) {
                RetroFutureLushCave.LOGGER.error("Load changes: {} failed for {}", s, dir, e);
            }
        }
        return keys;
    }

    public static boolean dontShow(File dir) {
        NBTTagCompound tag = read(dir);
        return tag != null && tag.getBoolean("DontShow");
    }

    public static boolean setDontShow(File dir) {
        NBTTagCompound tag = read(dir);
        if (tag == null) {
            tag = new NBTTagCompound();
        }
        tag.setBoolean("DontShow", true);
        return WorldUpgrade.writeAtomic(file(dir), tag);
    }

    @Nullable
    public static String backup(File dir) {
        NBTTagCompound tag = read(dir);
        return tag == null || !tag.hasKey("Backup") ? null : tag.getString("Backup");
    }

    public static File backupDir(File dir) {
        File root = dir.getAbsoluteFile().toPath().normalize().toFile().getParentFile();
        if (root != null && "saves".equals(root.getName()) && root.getParentFile() != null) {
            root = root.getParentFile();
        }
        return new File(root, "backups");
    }

    public static boolean backupFailed(File dir) {
        return FAILED.contains(dir.getAbsolutePath());
    }

    public static void atLoad(File dir, WorldInfo info) {
        FAILED.remove(dir.getAbsolutePath());
        List<String> keys = describe(dir, info);
        if (keys.isEmpty()) {
            return;
        }
        String done = backup(dir);
        for (String key : keys) {
            RetroFutureLushCave.LOGGER.warn("This world changes as it opens: {}", english(key));
        }
        if (done != null && new File(done).isFile()) {
            RetroFutureLushCave.LOGGER.info("The world's backup from before these changes is {}.", done);
            return;
        }
        File zip;
        long start = System.currentTimeMillis();
        try {
            zip = zip(dir, backupDir(dir));
        } catch (IOException | RuntimeException e) {
            FAILED.add(dir.getAbsolutePath());
            RetroFutureLushCave.LOGGER.error("Could not back up the world to {} ({}). It is left as it is: nothing "
                    + "above is done at this load.", backupDir(dir).getAbsolutePath(), e.toString());
            return;
        }
        NBTTagCompound tag = read(dir);
        if (tag == null) {
            tag = new NBTTagCompound();
        }
        tag.setString("Backup", zip.getAbsolutePath());
        tag.setLong("BackupTime", System.currentTimeMillis());
        WorldUpgrade.writeAtomic(file(dir), tag);
        RetroFutureLushCave.LOGGER.warn("The whole world was backed up first, to {} ({} MB, {} s).",
                zip.getAbsolutePath(), zip.length() / (1024 * 1024), (System.currentTimeMillis() - start) / 1000);
    }

    static File zip(File dir, File into) throws IOException {
        final Path base = dir.getAbsoluteFile().toPath();
        final String name = base.getFileName().toString();
        if (!into.isDirectory() && !into.mkdirs()) {
            throw new IOException("could not make " + into);
        }
        String stamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
        File zip = new File(into, stamp + "_" + name + ".zip");
        for (int i = 1; zip.exists(); i++) {
            zip = new File(into, stamp + "_" + name + "_" + i + ".zip");
        }
        File tmp = new File(into, zip.getName() + ".part");
        try (OutputStream out = Files.newOutputStream(tmp.toPath());
             final ZipOutputStream z = new ZipOutputStream(out)) {
            Files.walkFileTree(base, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    if (!"session.lock".equals(file.getFileName().toString())) {
                        String rel = base.relativize(file).toString().replace(File.separatorChar, '/');
                        z.putNextEntry(new ZipEntry(name + "/" + rel));
                        Files.copy(file, z);
                        z.closeEntry();
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException | RuntimeException e) {
            tmp.delete();
            throw e;
        }
        Files.move(tmp.toPath(), zip.toPath());
        return zip;
    }

    @SuppressWarnings("deprecation")
    private static String english(String key) {
        String s = net.minecraft.util.text.translation.I18n.translateToLocal(key);
        return s == null || s.equals(key) ? key : s;
    }

    private static File file(File dir) {
        return new File(new File(dir, "data"), FILE);
    }

    @Nullable
    private static NBTTagCompound read(File dir) {
        return WorldUpgrade.read(file(dir));
    }
}
