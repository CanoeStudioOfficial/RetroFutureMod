package com.canoestudio.retrofuturecore.structure;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import net.minecraft.launchwrapper.Launch;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

import javax.annotation.Nullable;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class DataPacks {

    public static final String DROP_IN = "retrofuturecore/structures";

    private static final List<Root> DROP_INS = new ArrayList<Root>();
    private static final Map<File, List<String>> JAR_NAMES = new java.util.HashMap<File, List<String>>();
    @Nullable
    private static List<File> classPathRoots;
    private static boolean dropInsScanned;

    private DataPacks() {
    }

    private abstract static class Root {
        final String name;
        final String base;

        Root(String name, String base) {
            this.name = name;
            this.base = base;
        }

        @Nullable
        abstract InputStream open(String path) throws IOException;

        abstract List<String> list(String prefix) throws IOException;

        @Override
        public String toString() {
            return this.name;
        }
    }

    private static final class FolderRoot extends Root {
        final File dir;

        FolderRoot(File dir, String base) {
            super(dir.getName(), base);
            this.dir = dir;
        }

        @Nullable
        @Override
        InputStream open(String path) throws IOException {
            File f = new File(this.dir, this.base + path);
            return f.isFile() ? new FileInputStream(f) : null;
        }

        @Override
        List<String> list(String prefix) {
            List<String> out = new ArrayList<String>();
            File start = new File(this.dir, this.base + prefix);
            walk(start, prefix.endsWith("/") ? prefix : prefix + "/", out);
            Collections.sort(out);
            return out;
        }

        private static void walk(File dir, String path, List<String> out) {
            File[] children = dir.listFiles();
            if (children == null) {
                return;
            }
            for (File c : children) {
                if (c.isDirectory()) {
                    walk(c, path + c.getName() + "/", out);
                } else {
                    out.add(path + c.getName());
                }
            }
        }
    }

    private static final class ArchiveRoot extends Root {
        final Map<String, byte[]> files = new LinkedHashMap<String, byte[]>();

        ArchiveRoot(File file) throws IOException {
            super(file.getName(), "");
            String base = null;
            try (ZipFile zip = new ZipFile(file)) {
                List<String> names = new ArrayList<String>();
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry e = entries.nextElement();
                    if (!e.isDirectory()) {
                        names.add(e.getName().replace('\\', '/'));
                    }
                }
                for (String n : names) {
                    if (n.startsWith("data/")) {
                        base = "";
                        break;
                    }
                    int slash = n.indexOf('/');
                    if (slash > 0 && n.startsWith("data/", slash + 1)) {
                        // One top folder holding the pack, as an archive of the pack's folder has it.
                        base = n.substring(0, slash + 1);
                    }
                }
                if (base == null) {
                    base = "";
                }
                for (String n : names) {
                    if (n.startsWith(base + "data/")) {
                        try (InputStream in = zip.getInputStream(zip.getEntry(n))) {
                            this.files.put(n.substring(base.length()), readAll(in));
                        }
                    }
                }
            }
        }

        @Nullable
        @Override
        InputStream open(String path) {
            byte[] b = this.files.get(path);
            return b == null ? null : new ByteArrayInputStream(b);
        }

        @Override
        List<String> list(String prefix) {
            String p = prefix.endsWith("/") ? prefix : prefix + "/";
            List<String> out = new ArrayList<String>();
            for (String n : this.files.keySet()) {
                if (n.startsWith(p)) {
                    out.add(n);
                }
            }
            Collections.sort(out);
            return out;
        }
    }

    static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    // ---- the drop-in folder

    public static File dropInFolder() {
        return new File(Loader.instance().getConfigDir(), DROP_IN);
    }

    public static synchronized void scanDropIns() {
        DROP_INS.clear();
        synchronized (JAR_NAMES) {
            JAR_NAMES.clear();
        }
        dropInsScanned = true;
        File folder = dropInFolder();
        if (!folder.isDirectory() && !folder.mkdirs()) {
            return;
        }
        File[] packs = folder.listFiles();
        if (packs == null) {
            return;
        }
        Arrays.sort(packs);
        for (File pack : packs) {
            Root root = openPack(pack, "Structure pack");
            if (root != null) {
                DROP_INS.add(root);
            }
        }
        if (!DROP_INS.isEmpty()) {
            RetroFutureCore.LOGGER.info("Structure packs in {}: {}", folder, DROP_INS);
        }
    }

    private static synchronized List<Root> dropIns() {
        if (!dropInsScanned) {
            scanDropIns();
        }
        return new ArrayList<Root>(DROP_INS);
    }

    public static List<String> dropInNames() {
        List<String> out = new ArrayList<String>();
        for (Root r : dropIns()) {
            out.add(r.name);
        }
        return out;
    }

    @Nullable
    private static Root openPack(File pack, String what) {
        String n = pack.getName().toLowerCase(Locale.ROOT);
        try {
            if (pack.isDirectory()) {
                String base = "";
                if (!new File(pack, "data").isDirectory()) {
                    File[] inner = pack.listFiles(f -> f.isDirectory() && new File(f, "data").isDirectory());
                    if (inner == null || inner.length != 1) {
                        RetroFutureCore.LOGGER.warn("{} {} has no data folder; it is left out.", what, pack);
                        return null;
                    }
                    base = inner[0].getName() + "/";
                }
                return new FolderRoot(pack, base);
            } else if (n.endsWith(".zip") || n.endsWith(".jar")) {
                return new ArchiveRoot(pack);
            }
        } catch (IOException | RuntimeException e) {
            RetroFutureCore.LOGGER.error("Could not read {} {}.", what.toLowerCase(Locale.ROOT), pack, e);
        }
        return null;
    }

    public static Map<ResourceLocation, JsonElement> listJson(String folder, File dropIns, String what) {
        Map<ResourceLocation, JsonElement> out = new LinkedHashMap<ResourceLocation, JsonElement>();
        for (Map.Entry<ResourceLocation, String> e : list(folder, ".json").entrySet()) {
            JsonElement json = json(e.getValue());
            if (json != null) {
                out.put(e.getKey(), json);
            }
        }
        if (!dropIns.isDirectory() && !dropIns.mkdirs()) {
            return out;
        }
        File[] packs = dropIns.listFiles();
        if (packs == null) {
            return out;
        }
        Arrays.sort(packs);
        for (File pack : packs) {
            Root r = openPack(pack, what);
            if (r == null) {
                continue;
            }
            Map<ResourceLocation, String> found = new LinkedHashMap<ResourceLocation, String>();
            try {
                collect(r, folder, ".json", found);
            } catch (IOException | RuntimeException e) {
                RetroFutureCore.LOGGER.error("Could not look through {} {}.", what.toLowerCase(Locale.ROOT), r, e);
                continue;
            }
            for (Map.Entry<ResourceLocation, String> e : found.entrySet()) {
                try {
                    InputStream in = r.open(e.getValue());
                    JsonElement json = in == null ? null : parse(in, r + ": " + e.getValue());
                    if (json != null) {
                        out.remove(e.getKey());
                        out.put(e.getKey(), json);
                    }
                } catch (IOException ex) {
                    RetroFutureCore.LOGGER.error("Could not read {} from {} {}.", e.getValue(), what.toLowerCase(Locale.ROOT), r, ex);
                }
            }
        }
        return out;
    }

    // ---- reading one file

    @Nullable
    public static InputStream open(String path) {
        for (Root r : dropIns()) {
            try {
                InputStream in = r.open(path);
                if (in != null) {
                    return in;
                }
            } catch (IOException e) {
                RetroFutureCore.LOGGER.error("Could not read {} from structure pack {}.", path, r, e);
            }
        }
        return DataPacks.class.getResourceAsStream("/" + path);
    }

    public static boolean exists(String path) {
        InputStream in = open(path);
        if (in == null) {
            return false;
        }
        try {
            in.close();
        } catch (IOException ignored) {
            // nothing to do
        }
        return true;
    }

    @Nullable
    public static JsonElement json(String path) {
        InputStream in = open(path);
        return in == null ? null : parse(in, path);
    }

    @Nullable
    private static JsonElement parse(InputStream in, String what) {
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader);
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Could not read {}.", what, e);
            return null;
        }
    }

    public static List<JsonElement> jsonAll(String path) {
        List<JsonElement> out = new ArrayList<JsonElement>();
        try {
            Enumeration<URL> urls = DataPacks.class.getClassLoader().getResources(path);
            Set<String> seen = new LinkedHashSet<String>();
            while (urls.hasMoreElements()) {
                URL u = urls.nextElement();
                if (seen.add(u.toString())) {
                    JsonElement e = parse(u.openStream(), u.toString());
                    if (e != null) {
                        out.add(e);
                    }
                }
            }
        } catch (IOException e) {
            RetroFutureCore.LOGGER.error("Could not list {} on the class path.", path, e);
        }
        for (Root r : dropIns()) {
            try {
                InputStream in = r.open(path);
                if (in != null) {
                    JsonElement e = parse(in, r + ": " + path);
                    if (e != null) {
                        out.add(e);
                    }
                }
            } catch (IOException e) {
                RetroFutureCore.LOGGER.error("Could not read {} from structure pack {}.", path, r, e);
            }
        }
        return out;
    }

    // ---- listing

    public static Map<ResourceLocation, String> list(String folder, String ext) {
        Map<ResourceLocation, String> out = new LinkedHashMap<ResourceLocation, String>();
        for (File root : classPathRoots()) {
            try {
                if (root.isDirectory()) {
                    collect(new FolderRoot(root, ""), folder, ext, out);
                } else if (root.isFile()) {
                    collectJar(root, folder, ext, out);
                }
            } catch (IOException | RuntimeException e) {
                RetroFutureCore.LOGGER.debug("Could not look through {} for {}: {}", root, folder, e.toString());
            }
        }
        for (Root r : dropIns()) {
            try {
                collect(r, folder, ext, out);
            } catch (IOException | RuntimeException e) {
                RetroFutureCore.LOGGER.error("Could not look through structure pack {}.", r, e);
            }
        }
        return out;
    }

    private static void collect(Root root, String folder, String ext, Map<ResourceLocation, String> out) throws IOException {
        if (root instanceof FolderRoot) {
            File data = new File(((FolderRoot) root).dir, root.base + "data");
            File[] namespaces = data.listFiles(File::isDirectory);
            if (namespaces == null) {
                return;
            }
            Arrays.sort(namespaces);
            for (File ns : namespaces) {
                String prefix = "data/" + ns.getName() + "/" + folder;
                for (String path : root.list(prefix)) {
                    add(path, folder, ext, out);
                }
            }
        } else {
            for (String path : root.list("data")) {
                add(path, folder, ext, out);
            }
        }
    }

    private static void collectJar(File jar, String folder, String ext, Map<ResourceLocation, String> out) throws IOException {
        for (String n : jarNames(jar)) {
            add(n, folder, ext, out);
        }
    }

    private static List<String> jarNames(File jar) throws IOException {
        List<String> names;
        synchronized (JAR_NAMES) {
            names = JAR_NAMES.get(jar);
        }
        if (names == null) {
            names = new ArrayList<String>();
            try (ZipFile zip = new ZipFile(jar)) {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry e = entries.nextElement();
                    String n = e.getName();
                    if (!e.isDirectory() && (n.startsWith("data/") || isAssetStructure(n))) {
                        names.add(n);
                    }
                }
            }
            Collections.sort(names);
            synchronized (JAR_NAMES) {
                JAR_NAMES.put(jar, names);
            }
        }
        return names;
    }

    private static boolean isAssetStructure(String n) {
        return n.startsWith("assets/") && n.endsWith(".nbt") && (n.contains("/structures/") || n.contains("/structure/"));
    }

    public static final class Found {
        public final String path;
        public final String root;
        private final Root dropIn;

        Found(String path, String root, @Nullable Root dropIn) {
            this.path = path;
            this.root = root;
            this.dropIn = dropIn;
        }

        @Nullable
        public InputStream open() throws IOException {
            if (this.dropIn != null) {
                return this.dropIn.open(this.path);
            }
            return DataPacks.class.getResourceAsStream("/" + this.path);
        }
    }

    public static List<Found> everyFile(StringBuilder stamp) {
        Map<String, Found> out = new LinkedHashMap<String, Found>();
        for (File root : classPathRoots()) {
            try {
                if (root.isDirectory()) {
                    List<String> paths = new ArrayList<String>();
                    for (String top : new String[] {"data", "assets"}) {
                        FolderRoot.walk(new File(root, top), top + "/", paths);
                    }
                    long newest = 0;
                    for (String path : paths) {
                        if (wanted(path)) {
                            out.put(path, new Found(path, root.getName(), null));
                            newest = Math.max(newest, new File(root, path).lastModified());
                        }
                    }
                    stamp.append(root).append('|').append(paths.size()).append('|').append(newest).append('\n');
                } else if (root.isFile()) {
                    for (String path : jarNames(root)) {
                        if (wanted(path)) {
                            out.put(path, new Found(path, root.getName(), null));
                        }
                    }
                    stamp.append(root).append('|').append(root.length()).append('|').append(root.lastModified()).append('\n');
                }
            } catch (IOException | RuntimeException e) {
                RetroFutureCore.LOGGER.debug("Could not look through {} for structure files: {}", root, e.toString());
            }
        }
        File folder = dropInFolder();
        for (Root r : dropIns()) {
            try {
                for (String path : r.list("data")) {
                    if (wanted(path)) {
                        out.put(path, new Found(path, r.name, r));
                    }
                }
            } catch (IOException | RuntimeException e) {
                RetroFutureCore.LOGGER.error("Could not look through structure pack {}.", r, e);
            }
            File f = new File(folder, r.name);
            stamp.append(f).append('|').append(f.isFile() ? f.length() : -1).append('|').append(newest(f)).append('\n');
        }
        return new ArrayList<Found>(out.values());
    }

    private static boolean wanted(String path) {
        if (isAssetStructure(path)) {
            return true;
        }
        if (!path.startsWith("data/")) {
            return false;
        }
        return path.endsWith(".nbt") && (path.contains("/structure/") || path.contains("/structures/"))
                || path.endsWith(".json") && path.contains("/worldgen/");
    }

    private static long newest(File f) {
        if (!f.isDirectory()) {
            return f.lastModified();
        }
        long n = f.lastModified();
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) {
                n = Math.max(n, newest(c));
            }
        }
        return n;
    }

    private static void add(String path, String folder, String ext, Map<ResourceLocation, String> out) {
        if (!path.startsWith("data/") || !path.endsWith(ext)) {
            return;
        }
        int slash = path.indexOf('/', 5);
        if (slash < 0) {
            return;
        }
        String ns = path.substring(5, slash);
        String prefix = "data/" + ns + "/" + folder + "/";
        if (!path.startsWith(prefix) || path.length() <= prefix.length() + ext.length()) {
            return;
        }
        String rest = path.substring(prefix.length(), path.length() - ext.length());
        try {
            ResourceLocation id = new ResourceLocation(ns, rest);
            // A later root replaces an earlier one's file of the same path; keep the order of first sight.
            out.put(id, path);
        } catch (RuntimeException e) {
            RetroFutureCore.LOGGER.debug("Skipping data file with an unusable name: {}", path);
        }
    }

    private static synchronized List<File> classPathRoots() {
        if (classPathRoots == null) {
            Set<File> roots = new LinkedHashSet<File>();
            for (ModContainer mod : Loader.instance().getModList()) {
                File source = mod.getSource();
                if (source != null && !source.getName().endsWith(".class")) {
                    roots.add(source.getAbsoluteFile());
                }
            }
            if (Launch.classLoader != null) {
                for (URL u : Launch.classLoader.getSources()) {
                    if (!"file".equals(u.getProtocol())) {
                        continue;
                    }
                    try {
                        File f = new File(u.toURI()).getAbsoluteFile();
                        if (f.isDirectory()) {
                            roots.add(f);
                        }
                    } catch (Exception ignored) {
                        // not a plain file URL
                    }
                }
            }
            classPathRoots = new ArrayList<File>(roots);
        }
        return classPathRoots;
    }
}
