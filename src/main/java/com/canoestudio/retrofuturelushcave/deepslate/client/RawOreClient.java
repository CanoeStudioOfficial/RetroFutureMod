package com.canoestudio.retrofuturelushcave.deepslate.client;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.deepslate.ModdedOres;
import com.canoestudio.retrofuturelushcave.deepslate.ModdedRawOres;

import com.google.common.collect.ImmutableSet;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.MetadataSerializer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nullable;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class RawOreClient {

    static final String[] LICENSED = {"mekanism", "techreborn", "forestry", "galacticraftcore", "iceandfire"};

    static final String ITEMS = "item/raw_ores/";
    static final String BLOCKS = "block/raw_ores/";

    private static final Map<ResourceLocation, byte[]> FILES = new ConcurrentHashMap<ResourceLocation, byte[]>();
    private static final Map<String, String> SOURCES = new LinkedHashMap<String, String>();

    private RawOreClient() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new RawOreClient());
        Minecraft mc = Minecraft.getMinecraft();
        try {
            List<IResourcePack> defaults = ReflectionHelper.getPrivateValue(Minecraft.class, mc, "defaultResourcePacks", "field_110449_ao");
            Pack pack = new Pack();
            defaults.add(pack);
            if (mc.getResourceManager() instanceof net.minecraft.client.resources.SimpleReloadableResourceManager) {
                ((net.minecraft.client.resources.SimpleReloadableResourceManager) mc.getResourceManager()).reloadResourcePack(pack);
            }
        } catch (RuntimeException e) {
            RetroFutureLushCave.LOGGER.warn("Raw ores: could not add the texture pack; other mods' raw ores will have no textures.", e);
        }
    }

    public static Map<String, String> sources() {
        return Collections.unmodifiableMap(SOURCES);
    }

    @SubscribeEvent
    public void registerModels(ModelRegistryEvent event) {
        for (ModdedRawOres.Metal m : ModdedRawOres.metals()) {
            if (m.own() || m.block() == null) {
                continue;
            }
            ModelLoader.setCustomModelResourceLocation(m.raw(), 0, new ModelResourceLocation(m.raw().getRegistryName(), "inventory"));
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(m.block()), 0,
                    new ModelResourceLocation(m.block().getRegistryName(), "inventory"));
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Textures

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.getMap() != mc.getTextureMapBlocks()) {
            return;
        }
        FILES.clear();
        SOURCES.clear();
        IResourceManager rm = mc.getResourceManager();
        BufferedImage itemShape = read(rm, new ResourceLocation(RetroFutureLushCave.MOD_ID, "textures/item/raw_iron.png"));
        BufferedImage blockShape = read(rm, new ResourceLocation(RetroFutureLushCave.MOD_ID, "textures/block/raw_iron_block.png"));
        BufferedImage stone = read(rm, new ResourceLocation("minecraft", "textures/blocks/stone.png"));
        TextureMap map = event.getMap();
        for (ModdedRawOres.Metal m : ModdedRawOres.metals()) {
            if (m.own() || m.block() == null) {
                continue;
            }
            ResourceLocation itemTex = new ResourceLocation(RetroFutureLushCave.MOD_ID, ITEMS + m.path);
            ResourceLocation blockTex = new ResourceLocation(RetroFutureLushCave.MOD_ID, BLOCKS + m.path + "_block");
            String source = "none";
            byte[] licensed = null;
            for (String mod : LICENSED) {
                if (m.mods().contains(mod)) {
                    licensed = bytes(rm, new ResourceLocation(RetroFutureLushCave.MOD_ID, "textures/" + ITEMS + mod + "/" + m.path + ".png"));
                    if (licensed != null) {
                        source = "licensed:" + mod;
                        break;
                    }
                }
            }
            // The first resource load comes before post-init activates metals: a metal whose ores are known already is drawn.
            boolean known = m.active() || !m.oreNames().isEmpty();
            int[] palette = known ? palette(mc, rm, m, stone) : null;
            if (licensed == null) {
                source = palette != null ? lastPaletteSource : "raw iron's colors";
            }
            if (licensed != null) {
                FILES.put(file(itemTex), licensed);
            } else if (palette != null && itemShape != null) {
                put(file(itemTex), recolor(itemShape, palette));
            } else if (itemShape != null) {
                put(file(itemTex), itemShape);
            }
            if (palette != null && blockShape != null) {
                put(file(blockTex), recolor(blockShape, palette));
            } else if (blockShape != null) {
                put(file(blockTex), blockShape);
            }
            map.registerSprite(itemTex);
            map.registerSprite(blockTex);
            if (known) {
                SOURCES.put(m.name, source);
            }
        }
        if (!SOURCES.isEmpty()) {
            RetroFutureLushCave.LOGGER.info("Raw ores: textures {}", SOURCES);
        }
    }

    private static String lastPaletteSource = "none";

    @Nullable
    private static int[] palette(Minecraft mc, IResourceManager rm, ModdedRawOres.Metal m, @Nullable BufferedImage stone) {
        List<ItemStack> ingots = new ArrayList<ItemStack>();
        if (!m.ingot().isEmpty()) {
            ingots.add(m.ingot());
        }
        ingots.addAll(OreDictionary.getOres("ingot" + m.name, false));
        for (ItemStack ingot : ingots) {
            BufferedImage img = itemTexture(rm, ingot);
            if (img != null) {
                int[] p = pixels(img, null);
                if (p.length >= 8) {
                    lastPaletteSource = "ingot";
                    return p;
                }
            }
        }
        for (ModdedOres.Form f : ModdedOres.forms()) {
            if (!f.confirmed() || !m.dropsFrom(f.original)) {
                continue;
            }
            BufferedImage img = blockTexture(mc, rm, f.original);
            if (img != null) {
                int[] p = pixels(img, stone);
                if (p.length >= 8) {
                    lastPaletteSource = "ore";
                    return p;
                }
            }
        }
        return null;
    }

    @Nullable
    private static BufferedImage itemTexture(IResourceManager rm, ItemStack stack) {
        ModelResourceLocation mrl = null;
        try {
            Map<?, ModelResourceLocation> custom = ReflectionHelper.getPrivateValue(ModelLoader.class, null, "customModels");
            for (Map.Entry<?, ModelResourceLocation> e : custom.entrySet()) {
                Object key = e.getKey();
                if (key instanceof org.apache.commons.lang3.tuple.Pair) {
                    org.apache.commons.lang3.tuple.Pair<?, ?> p = (org.apache.commons.lang3.tuple.Pair<?, ?>) key;
                    Object d = p.getLeft();
                    if (d instanceof net.minecraftforge.registries.IRegistryDelegate
                            && ((net.minecraftforge.registries.IRegistryDelegate<?>) d).get() == stack.getItem()
                            && Integer.valueOf(stack.getMetadata()).equals(p.getRight())) {
                        mrl = e.getValue();
                        break;
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // The default name below.
        }
        if (mrl == null && stack.getItem().getRegistryName() != null) {
            mrl = new ModelResourceLocation(stack.getItem().getRegistryName(), "inventory");
        }
        if (mrl == null) {
            return null;
        }
        try {
            IModel model = ModelLoaderRegistry.getModelOrMissing(mrl);
            for (ResourceLocation t : model.getTextures()) {
                if (t.getPath().startsWith("missingno")) {
                    continue;
                }
                BufferedImage img = read(rm, file(t));
                if (img != null) {
                    return img;
                }
            }
        } catch (Exception | LinkageError e) {
            RetroFutureLushCave.LOGGER.debug("Raw ores: no model for {}", stack, e);
        }
        return null;
    }

    @Nullable
    private static BufferedImage blockTexture(Minecraft mc, IResourceManager rm, IBlockState st) {
        try {
            net.minecraft.client.renderer.block.model.ModelManager manager =
                    ReflectionHelper.getPrivateValue(Minecraft.class, mc, "modelManager", "field_175617_aL");
            Block b = st.getBlock();
            ModelResourceLocation mrl = manager.getBlockModelShapes().getBlockStateMapper().getVariants(b).get(st);
            if (mrl == null) {
                return null;
            }
            List<ResourceLocation> textures = new ArrayList<ResourceLocation>();
            collect(mrl, textures, new java.util.HashSet<ResourceLocation>(), 0);
            for (ResourceLocation t : textures) {
                BufferedImage img = read(rm, file(t));
                if (img != null && !t.getPath().contains("stone")) {
                    return img;
                }
            }
        } catch (Exception | LinkageError e) {
            RetroFutureLushCave.LOGGER.debug("Raw ores: no model for {}", st, e);
        }
        return null;
    }

    private static void collect(ResourceLocation loc, List<ResourceLocation> list, Set<ResourceLocation> seen, int depth) {
        if (depth > 16 || !seen.add(loc)) {
            return;
        }
        IModel model = ModelLoaderRegistry.getModelOrMissing(loc);
        for (ResourceLocation t : model.getTextures()) {
            if (!t.getPath().startsWith("missingno") && !list.contains(t)) {
                list.add(t);
            }
        }
        for (ResourceLocation parent : model.getDependencies()) {
            collect(parent, list, seen, depth + 1);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Recoloring

    static int luma(int argb) {
        return (((argb >> 16) & 0xFF) * 299 + ((argb >> 8) & 0xFF) * 587 + (argb & 0xFF) * 114) / 1000;
    }

    static int[] pixels(BufferedImage img, @Nullable BufferedImage stone) {
        int w = img.getWidth();
        int h = Math.min(img.getHeight(), w);
        List<Integer> out = new ArrayList<Integer>();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = img.getRGB(x, y);
                if ((c >>> 24) < 128) {
                    continue;
                }
                if (stone != null) {
                    int s = stone.getRGB(x * stone.getWidth() / w, y * Math.min(stone.getHeight(), stone.getWidth()) / h);
                    if (OrePainter.near(c, s, OrePainter.TOLERANCE + 10)) {
                        continue;
                    }
                }
                out.add(c | 0xFF000000);
            }
        }
        Collections.sort(out, (a, b) -> Integer.compare(luma(a), luma(b)));
        int from = out.size() / 10;
        int to = out.size() - out.size() / 20;
        int[] p = new int[Math.max(0, to - from)];
        for (int i = 0; i < p.length; i++) {
            p[i] = out.get(from + i);
        }
        return p;
    }

    static BufferedImage recolor(BufferedImage shape, int[] palette) {
        int w = shape.getWidth();
        int h = shape.getHeight();
        List<Integer> shades = new ArrayList<Integer>();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = shape.getRGB(x, y) | 0xFF000000;
                if ((shape.getRGB(x, y) >>> 24) != 0 && !shades.contains(c)) {
                    shades.add(c);
                }
            }
        }
        Collections.sort(shades, (a, b) -> Integer.compare(luma(a), luma(b)));
        Map<Integer, Integer> to = new java.util.HashMap<Integer, Integer>();
        int k = shades.size();
        for (int i = 0; i < k; i++) {
            int lo = (int) ((long) palette.length * i / k);
            int hi = Math.max(lo + 1, (int) ((long) palette.length * (i + 1) / k));
            long r = 0, g = 0, b = 0;
            int n = 0;
            for (int j = lo; j < hi && j < palette.length; j++) {
                r += (palette[j] >> 16) & 0xFF;
                g += (palette[j] >> 8) & 0xFF;
                b += palette[j] & 0xFF;
                n++;
            }
            if (n == 0) {
                continue;
            }
            to.put(shades.get(i), (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n));
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = shape.getRGB(x, y);
                Integer m = to.get(c | 0xFF000000);
                out.setRGB(x, y, (c >>> 24) == 0 || m == null ? c : (c & 0xFF000000) | m);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------
    // Files

    private static ResourceLocation file(ResourceLocation sprite) {
        return new ResourceLocation(sprite.getNamespace(), "textures/" + sprite.getPath() + ".png");
    }

    @Nullable
    private static BufferedImage read(IResourceManager rm, ResourceLocation loc) {
        try (IResource r = rm.getResource(loc)) {
            BufferedImage img = ImageIO.read(r.getInputStream());
            return img == null ? null : OrePainter.argb(img);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    @Nullable
    private static byte[] bytes(IResourceManager rm, ResourceLocation loc) {
        try (IResource r = rm.getResource(loc)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            InputStream in = r.getInputStream();
            for (int n; (n = in.read(buf)) > 0; ) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static void put(ResourceLocation file, BufferedImage img) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            FILES.put(file, out.toByteArray());
        } catch (IOException ignored) {
            // No texture: the missing texture shows.
        }
    }

    @Nullable
    public static byte[] served(ResourceLocation file) {
        return FILES.get(file);
    }

    static final class Pack implements IResourcePack {

        @Nullable
        private static ModdedRawOres.Metal metal(String path, String folder, String ext, boolean block) {
            if (!path.startsWith(folder) || !path.endsWith(ext)) {
                return null;
            }
            String name = path.substring(folder.length(), path.length() - ext.length());
            if (block) {
                if (!name.endsWith("_block")) {
                    return null;
                }
                name = name.substring(0, name.length() - "_block".length());
            }
            for (ModdedRawOres.Metal m : ModdedRawOres.metals()) {
                if (!m.own() && m.block() != null && m.path.equals(name)) {
                    return m;
                }
            }
            return null;
        }

        @Nullable
        private static String json(ResourceLocation loc) {
            if (!RetroFutureLushCave.MOD_ID.equals(loc.getNamespace())) {
                return null;
            }
            String p = loc.getPath();
            String id = RetroFutureLushCave.MOD_ID;
            ModdedRawOres.Metal m = metal(p, "blockstates/", ".json", true);
            if (m != null) {
                String model = id + ":" + m.path + "_block";
                return "{\"variants\":{\"normal\":{\"model\":\"" + model + "\"},\"inventory\":{\"model\":\"" + model + "\"}}}";
            }
            m = metal(p, "models/block/", ".json", true);
            if (m != null) {
                return "{\"parent\":\"block/cube_all\",\"textures\":{\"all\":\"" + id + ":" + BLOCKS + m.path + "_block\"}}";
            }
            m = metal(p, "models/item/", ".json", true);
            if (m != null) {
                return "{\"parent\":\"" + id + ":block/" + m.path + "_block\"}";
            }
            m = metal(p, "models/item/", ".json", false);
            if (m != null) {
                return "{\"parent\":\"item/generated\",\"textures\":{\"layer0\":\"" + id + ":" + ITEMS + m.path + "\"}}";
            }
            return null;
        }

        @Override
        public InputStream getInputStream(ResourceLocation location) throws IOException {
            byte[] b = FILES.get(location);
            if (b == null) {
                String j = json(location);
                b = j == null ? null : j.getBytes(StandardCharsets.UTF_8);
            }
            if (b == null) {
                throw new FileNotFoundException(location.toString());
            }
            return new ByteArrayInputStream(b);
        }

        @Override
        public boolean resourceExists(ResourceLocation location) {
            if (!RetroFutureLushCave.MOD_ID.equals(location.getNamespace())) {
                return false;
            }
            String p = location.getPath();
            if (p.startsWith("textures/" + ITEMS) || p.startsWith("textures/" + BLOCKS)) {
                return FILES.containsKey(location);
            }
            return p.contains("raw_") && json(location) != null;
        }

        @Override
        public Set<String> getResourceDomains() {
            return ImmutableSet.of(RetroFutureLushCave.MOD_ID);
        }

        @Nullable
        @Override
        public <T extends IMetadataSection> T getPackMetadata(MetadataSerializer serializer, String section) {
            return null;
        }

        @Override
        public BufferedImage getPackImage() throws IOException {
            throw new FileNotFoundException("pack.png");
        }

        @Override
        public String getPackName() {
            return RetroFutureLushCave.MOD_ID + ":raw_ores";
        }
    }
}
