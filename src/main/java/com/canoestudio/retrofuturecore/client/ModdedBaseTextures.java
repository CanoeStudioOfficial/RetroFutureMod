package com.canoestudio.retrofuturecore.client;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;
import javax.imageio.ImageIO;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.MetadataSerializer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ModdedBaseTextures {

    private static final ResourceLocation[] BASES = {new ResourceLocation("minecraft", "textures/blocks/netherrack.png")};

    private static final byte[] NONE = new byte[0];

    private static Pack pack;
    private static volatile BufferedImage[][] bases = new BufferedImage[0][];
    private static final Map<ResourceLocation, byte[]> DONE = new ConcurrentHashMap<ResourceLocation, byte[]>();
    public static volatile boolean disabledForTest;

    private ModdedBaseTextures() {
    }

    static void install(List<IResourcePack> defaults) {
        pack = new Pack(defaults);
        defaults.add(pack);
        MinecraftForge.EVENT_BUS.register(new ModdedBaseTextures());
    }

    public static Set<ResourceLocation> repainted() {
        Set<ResourceLocation> out = new LinkedHashSet<ResourceLocation>();
        for (Map.Entry<ResourceLocation, byte[]> e : DONE.entrySet()) {
            if (e.getValue() != NONE) {
                out.add(e.getKey());
            }
        }
        return out;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void stitchPre(TextureStitchEvent.Pre event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.getMap() != mc.getTextureMapBlocks()) {
            return;
        }
        DONE.clear();
        java.util.List<BufferedImage[]> now = new java.util.ArrayList<BufferedImage[]>();
        for (ResourceLocation base : disabledForTest ? new ResourceLocation[0] : BASES) {
            BufferedImage current = null;
            try (IResource r = mc.getResourceManager().getResource(base)) {
                current = BasePainter.argb(ImageIO.read(r.getInputStream()));
            } catch (IOException | RuntimeException e) {
                RetroFutureCore.LOGGER.debug("Modded textures: no {}", base, e);
            }
            if (current == null) {
                continue;
            }
            for (BufferedImage look : looks(mc, base)) {
                if (!same(look, current)) {
                    now.add(new BufferedImage[] {look, current});
                }
            }
        }
        bases = now.toArray(new BufferedImage[0][]);
    }

    @SubscribeEvent
    public void stitchPost(TextureStitchEvent.Post event) {
        if (event.getMap() != Minecraft.getMinecraft().getTextureMapBlocks() || bases.length == 0) {
            return;
        }
        Map<String, Integer> byMod = new TreeMap<String, Integer>();
        for (ResourceLocation r : repainted()) {
            byMod.merge(r.getNamespace(), 1, Integer::sum);
        }
        RetroFutureCore.LOGGER.info("Modded textures: {} block texture(s) redrawn on the netherrack in use {}", repainted().size(), byMod);
    }

    private static List<BufferedImage> looks(Minecraft mc, ResourceLocation base) {
        List<BufferedImage> out = new java.util.ArrayList<BufferedImage>();
        try (InputStream in = mc.getResourcePackRepository().rprDefaultResourcePack.getInputStream(base)) {
            out.add(BasePainter.argb(ImageIO.read(in)));
        } catch (IOException | RuntimeException e) {
            RetroFutureCore.LOGGER.debug("Modded textures: no 1.12.2 {}", base, e);
        }
        String file = "assets/" + base.getNamespace() + "/" + base.getPath();
        for (TextureLayers.Layer layer : TextureLayers.all()) {
            if (layer.has(file)) {
                try (InputStream in = ModdedBaseTextures.class.getResourceAsStream(layer.resource(file))) {
                    if (in != null) {
                        out.add(BasePainter.argb(ImageIO.read(in)));
                    }
                } catch (IOException | RuntimeException e) {
                    RetroFutureCore.LOGGER.debug("Modded textures: no {} in layer {}", base, layer, e);
                }
            }
        }
        return out;
    }

    private static boolean same(BufferedImage a, BufferedImage b) {
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) {
            return false;
        }
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    return false;
                }
            }
        }
        return true;
    }

    static boolean candidate(ResourceLocation loc) {
        String p = loc.getPath();
        return !"minecraft".equals(loc.getNamespace()) && (p.startsWith("textures/blocks/") || p.startsWith("textures/block/"))
                && p.endsWith(".png");
    }

    private static final class Pack implements IResourcePack {

        private final List<IResourcePack> defaults;

        Pack(List<IResourcePack> defaults) {
            this.defaults = defaults;
        }

        @Nullable
        private IResourcePack below(ResourceLocation loc) {
            int at = defaults.indexOf(this);
            for (int i = (at < 0 ? defaults.size() : at) - 1; i >= 0; i--) {
                IResourcePack p = defaults.get(i);
                try {
                    if (p.resourceExists(loc)) {
                        return p;
                    }
                } catch (RuntimeException ignored) {
                    // A broken pack serves nothing here.
                }
            }
            return null;
        }

        private byte[] repaint(ResourceLocation loc) {
            byte[] done = DONE.get(loc);
            if (done != null) {
                return done;
            }
            BufferedImage[][] now = bases;
            byte[] out = NONE;
            IResourcePack from = now.length == 0 ? null : below(loc);
            if (from != null) {
                try (InputStream in = from.getInputStream(loc)) {
                    BufferedImage img = ImageIO.read(in);
                    BufferedImage painted = img == null ? null : BasePainter.argb(img);
                    for (BufferedImage[] base : now) {
                        if (painted == null) {
                            break;
                        }
                        BufferedImage p = BasePainter.repaint(painted, base[0], base[1]);
                        if (p != null) {
                            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                            ImageIO.write(p, "png", bytes);
                            out = bytes.toByteArray();
                            painted = p;
                        }
                    }
                } catch (IOException | RuntimeException e) {
                    RetroFutureCore.LOGGER.debug("Modded textures: could not read {}", loc, e);
                }
            }
            DONE.put(loc, out);
            return out;
        }

        @Override
        public InputStream getInputStream(ResourceLocation loc) throws IOException {
            String p = loc.getPath();
            if (p.endsWith(".png.mcmeta")) {
                ResourceLocation image = new ResourceLocation(loc.getNamespace(), p.substring(0, p.length() - ".mcmeta".length()));
                IResourcePack from = candidate(image) && repaint(image) != NONE ? below(loc) : null;
                if (from != null) {
                    return from.getInputStream(loc);
                }
            } else if (candidate(loc)) {
                byte[] b = repaint(loc);
                if (b != NONE) {
                    return new ByteArrayInputStream(b);
                }
            }
            throw new FileNotFoundException(loc.toString());
        }

        @Override
        public boolean resourceExists(ResourceLocation loc) {
            if (bases.length == 0) {
                return false;
            }
            String p = loc.getPath();
            if (p.endsWith(".png.mcmeta")) {
                ResourceLocation image = new ResourceLocation(loc.getNamespace(), p.substring(0, p.length() - ".mcmeta".length()));
                return candidate(image) && repaint(image) != NONE && below(loc) != null;
            }
            return candidate(loc) && repaint(loc) != NONE;
        }

        @Override
        public Set<String> getResourceDomains() {
            Set<String> out = new LinkedHashSet<String>();
            for (IResourcePack p : defaults) {
                if (p != this) {
                    try {
                        out.addAll(p.getResourceDomains());
                    } catch (RuntimeException ignored) {
                        // Not ours to fix.
                    }
                }
            }
            out.remove("minecraft");
            return out;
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
            return RetroFutureCore.MOD_ID + ":modded_bases";
        }
    }
}
