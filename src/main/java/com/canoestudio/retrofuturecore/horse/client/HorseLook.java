package com.canoestudio.retrofuturecore.horse.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import org.apache.logging.log4j.Level;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.client.ModernTextures;
import com.canoestudio.retrofuturecore.client.TextureLayers;
import com.canoestudio.retrofuturecore.util.RetroFutureCheck;
import com.canoestudio.retrofuturecore.util.ModOwner;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderAbstractHorse;
import net.minecraft.client.renderer.entity.RenderHorse;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityDonkey;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityMule;
import net.minecraft.entity.passive.EntitySkeletonHorse;
import net.minecraft.entity.passive.EntityZombieHorse;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class HorseLook {

    public static final String VERSION = "1.14";

    private static final String TEXTURES = "assets/minecraft/textures/entity/horse/";
    private static final Set<String> KNOWN_LAYERS = new HashSet<String>(Collections.singletonList(
            "com.canoestudio.retrofuturevillageandpillage.flora.client.LayerLeatherHorseArmor"));

    private enum Kind {
        HORSE(EntityHorse.class, RenderHorse.class, "horse"),
        DONKEY(EntityDonkey.class, RenderAbstractHorse.class, "donkey"),
        MULE(EntityMule.class, RenderAbstractHorse.class, "mule"),
        SKELETON(EntitySkeletonHorse.class, RenderAbstractHorse.class, "skeleton horse"),
        ZOMBIE(EntityZombieHorse.class, RenderAbstractHorse.class, "zombie horse");

        final Class<? extends AbstractHorse> entity;
        final Class<?> vanilla;
        final String name;

        Kind(Class<? extends AbstractHorse> entity, Class<?> vanilla, String name) {
            this.entity = entity;
            this.vanilla = vanilla;
            this.name = name;
        }

        List<String> files() {
            List<String> out = new ArrayList<String>();
            switch (this) {
                case HORSE:
                    for (String coat : ModernHorseRender.COATS) {
                        out.add(TEXTURES + "horse_" + coat + ".png");
                    }
                    for (String marking : ModernHorseRender.MARKINGS) {
                        if (marking != null) {
                            out.add(TEXTURES + "horse_markings_" + marking + ".png");
                        }
                    }
                    for (String armor : new String[] {"iron", "gold", "diamond"}) {
                        out.add(TEXTURES + "armor/horse_armor_" + armor + ".png");
                    }
                    break;
                case DONKEY:
                    out.add(TEXTURES + "donkey.png");
                    break;
                case MULE:
                    out.add(TEXTURES + "mule.png");
                    break;
                case SKELETON:
                    out.add(TEXTURES + "horse_skeleton.png");
                    break;
                default:
                    out.add(TEXTURES + "horse_zombie.png");
                    break;
            }
            return out;
        }
    }

    private static final Map<Class<?>, Kind> BY_ENTITY = new IdentityHashMap<Class<?>, Kind>();
    private static final Map<Kind, ModernHorseRender> MODERN = new LinkedHashMap<Kind, ModernHorseRender>();
    private static final Map<Kind, String> FOREIGN = new LinkedHashMap<Kind, String>();
    private static final Map<Render<?>, Integer> CHECKED = new IdentityHashMap<Render<?>, Integer>();
    private static volatile Set<String> withheld = Collections.emptySet();
    private static boolean built;
    private static boolean applied;

    static {
        for (Kind k : Kind.values()) {
            BY_ENTITY.put(k.entity, k);
        }
    }

    private HorseLook() {
    }

    public static void preInit() {
        MinecraftForge.EVENT_BUS.register(new HorseLook());
        TextureLayers.withhold(file -> withheld.contains(file));
    }

    public static void loadComplete() {
        build();
        refresh("at load complete");
    }

    public static boolean active() {
        return ModernTextures.isActive() || modernPack;
    }

    private static volatile boolean modernPack;

    private static void claim(Map<Kind, String> foreign) {
        IResourceManager manager = Minecraft.getMinecraft().getResourceManager();
        boolean any = false;
        for (Kind k : Kind.values()) {
            for (String file : k.files()) {
                String name = file.substring("assets/minecraft/textures/".length(), file.length() - ".png".length());
                if (foreign.containsKey(k)) {
                    com.canoestudio.retrofuturecore.client.modernpacks.ModernModels.release(name);
                } else {
                    com.canoestudio.retrofuturecore.client.modernpacks.ModernModels.claim(name);
                    any |= com.canoestudio.retrofuturecore.client.modernpacks.ModernModels.servedLater(manager, name);
                }
            }
        }
        modernPack = any;
    }

    private static void build() {
        if (built) {
            return;
        }
        built = true;
        RenderManager rm = Minecraft.getMinecraft().getRenderManager();
        MODERN.put(Kind.HORSE, new ModernHorseRender(rm, new ModernHorseModel(0.0F), 1.1F, null));
        MODERN.put(Kind.DONKEY, new ModernHorseRender(rm, new ModernChestedHorseModel(0.0F), 0.87F,
                new ResourceLocation("textures/entity/horse/donkey.png")));
        MODERN.put(Kind.MULE, new ModernHorseRender(rm, new ModernChestedHorseModel(0.0F), 0.92F,
                new ResourceLocation("textures/entity/horse/mule.png")));
        MODERN.put(Kind.SKELETON, new ModernHorseRender(rm, new ModernHorseModel(0.0F), 1.0F,
                new ResourceLocation("textures/entity/horse/horse_skeleton.png")));
        MODERN.put(Kind.ZOMBIE, new ModernHorseRender(rm, new ModernHorseModel(0.0F), 1.0F,
                new ResourceLocation("textures/entity/horse/horse_zombie.png")));
        // A resource pack picked or dropped since: whose textures each kind has may have changed.
        if (Minecraft.getMinecraft().getResourceManager() instanceof IReloadableResourceManager) {
            ((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager())
                    .registerReloadListener(manager -> refresh("after a resource reload"));
        }
    }

    private static void refresh(String when) {
        RenderManager rm = Minecraft.getMinecraft().getRenderManager();
        Map<Kind, String> foreign = new LinkedHashMap<Kind, String>();
        for (Kind k : Kind.values()) {
            Render<?> current = unwrap(rm.entityRenderMap.get(k.entity));
            String why = foreignReason(k, current);
            if (why != null) {
                foreign.put(k, why);
            }
        }
        apply(foreign, when);
    }

    private static synchronized void apply(Map<Kind, String> foreign, String when) {
        claim(foreign);
        if (applied && foreign.equals(FOREIGN)) {
            return;
        }
        applied = true;
        Set<Kind> changed = new HashSet<Kind>(FOREIGN.keySet());
        changed.addAll(foreign.keySet());
        Set<Kind> both = new HashSet<Kind>(FOREIGN.keySet());
        both.retainAll(foreign.keySet());
        changed.removeAll(both);
        FOREIGN.clear();
        FOREIGN.putAll(foreign);
        Set<String> held = new HashSet<String>();
        for (Kind k : foreign.keySet()) {
            held.addAll(k.files());
        }
        withheld = Collections.unmodifiableSet(held);
        List<String> mine = new ArrayList<String>();
        for (Kind k : Kind.values()) {
            if (!foreign.containsKey(k)) {
                mine.add(k.name);
            }
        }
        RetroFutureCore.LOGGER.info("Horse look: the newer horse model draws {} ({}){}.", mine.isEmpty() ? "no horses" : String.join(", ", mine),
                when, active() ? "" : "; off while Core's modern textures are off");
        for (Map.Entry<Kind, String> e : foreign.entrySet()) {
            RetroFutureCheck.log(Level.INFO, "horse-look:" + e.getKey(), "horse look: the " + e.getKey().name + " " + e.getValue()
                    + "; RetroFutureCore leaves it 1.12.2's model and textures.");
        }
        if (!changed.isEmpty()) {
            reload(changed);
        }
    }

    private static void reload(Set<Kind> kinds) {
        Minecraft mc = Minecraft.getMinecraft();
        TextureManager tm = mc.getTextureManager();
        if (tm == null) {
            return;
        }
        Map<ResourceLocation, ITextureObject> all;
        try {
            all = ObfuscationReflectionHelper.getPrivateValue(TextureManager.class, tm, "field_110585_a");
        } catch (RuntimeException e) {
            return;
        }
        Set<String> files = new HashSet<String>();
        for (Kind k : kinds) {
            files.addAll(k.files());
        }
        for (Map.Entry<ResourceLocation, ITextureObject> e : new ArrayList<Map.Entry<ResourceLocation, ITextureObject>>(all.entrySet())) {
            ResourceLocation rl = e.getKey();
            String file = "assets/" + rl.getNamespace() + "/" + rl.getPath();
            // The layered horse textures (vanilla's horse/..., Core's retrofuturecore:horse/...) are made of these files.
            boolean layered = kinds.contains(Kind.HORSE) && rl.getPath().startsWith("horse/");
            if (files.contains(file) || layered) {
                try {
                    e.getValue().loadTexture(mc.getResourceManager());
                } catch (Exception ex) {
                    RetroFutureCore.LOGGER.warn("Horse look: could not read {} again", rl, ex);
                }
            }
        }
    }

    @Nullable
    private static String foreignReason(Kind k, @Nullable Render<?> current) {
        if (current == null) {
            return "has no renderer";
        }
        if (current.getClass() != k.vanilla) {
            return "is drawn by " + current.getClass().getName() + " from " + ModOwner.ofClass(current.getClass());
        }
        String layer = foreignLayer(current);
        if (layer != null) {
            return "has a render layer " + layer + " from " + ModOwner.ofClassName(layer) + " for 1.12.2's model";
        }
        String pack = overridingPack(k);
        if (pack != null) {
            return "has its textures from " + pack + ", laid out for 1.12.2's model";
        }
        return null;
    }

    @Nullable
    private static String foreignLayer(Render<?> render) {
        List<LayerRenderer<?>> layers = layers(render);
        if (layers == null) {
            return null;
        }
        for (LayerRenderer<?> layer : layers) {
            if (!KNOWN_LAYERS.contains(layer.getClass().getName())) {
                return layer.getClass().getName();
            }
        }
        return null;
    }

    @Nullable
    private static List<LayerRenderer<?>> layers(Render<?> render) {
        if (!(render instanceof RenderLivingBase)) {
            return null;
        }
        try {
            return ObfuscationReflectionHelper.getPrivateValue(RenderLivingBase.class, (RenderLivingBase<?>) render, "field_177097_h");
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Nullable
    private static Render<?> unwrap(@Nullable Render<?> render) {
        if (render != null && render.getClass().getSimpleName().equals("BabyWrapper")) {
            try {
                Object inner = render.getClass().getMethod("vanilla").invoke(render);
                if (inner instanceof Render) {
                    return (Render<?>) inner;
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                RetroFutureCheck.failedOnce("horse-unwrap", "horse look: could not see under " + render.getClass().getName(), e);
            }
        }
        return render;
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        if (event.getWorld().isRemote && built) {
            refresh("on joining a world");
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRender(RenderLivingEvent.Pre<EntityLivingBase> event) {
        if (!built) {
            return;
        }
        EntityLivingBase entity = event.getEntity();
        Kind kind = BY_ENTITY.get(entity.getClass());
        if (kind == null) {
            return;
        }
        Render<?> renderer = event.getRenderer();
        if (renderer.getClass() != kind.vanilla || FOREIGN.containsKey(kind) || !active()) {
            return;
        }
        if (layersChanged(kind, renderer)) {
            return;
        }
        ModernHorseRender modern = MODERN.get(kind);
        modern.setRenderOutlines(outlines(renderer));
        event.setCanceled(true);
        ((Render) modern).doRender((Entity) entity, event.getX(), event.getY(), event.getZ(), entity.rotationYaw,
                event.getPartialRenderTick());
    }

    private static boolean layersChanged(Kind kind, Render<?> renderer) {
        List<LayerRenderer<?>> layers = layers(renderer);
        int size = layers == null ? 0 : layers.size();
        Integer seen = CHECKED.get(renderer);
        if (seen != null && seen == size) {
            return false;
        }
        CHECKED.put(renderer, size);
        String why = foreignReason(kind, renderer);
        if (why == null) {
            return false;
        }
        Map<Kind, String> foreign = new LinkedHashMap<Kind, String>(FOREIGN);
        foreign.put(kind, why);
        apply(foreign, "on drawing one");
        return true;
    }

    @Nullable
    private static String overridingPack(Kind kind) {
        ResourcePackRepository repository = Minecraft.getMinecraft().getResourcePackRepository();
        List<IResourcePack> packs = new ArrayList<IResourcePack>();
        for (ResourcePackRepository.Entry entry : repository.getRepositoryEntries()) {
            // What the game reads: a modern pack's view never serves horses (client.modernpacks.ModernPack).
            packs.add(com.canoestudio.retrofuturecore.client.modernpacks.ModernPacks.view(entry.getResourcePack()));
        }
        if (repository.getServerResourcePack() != null) {
            packs.add(com.canoestudio.retrofuturecore.client.modernpacks.ModernPacks.view(repository.getServerResourcePack()));
        }
        String prefix = "assets/minecraft/";
        for (IResourcePack pack : packs) {
            for (String file : kind.files()) {
                ResourceLocation location = new ResourceLocation("minecraft", file.substring(prefix.length()));
                String name = location.getPath().substring("textures/".length(), location.getPath().length() - ".png".length());
                try {
                    // A modern pack's 1.14 file, which the newer model draws, is no override.
                    if (pack.resourceExists(location) && !com.canoestudio.retrofuturecore.client.modernpacks.ModernModels.servesLater(pack, name)) {
                        return pack.getPackName() + " (" + location.getPath() + ")";
                    }
                } catch (RuntimeException e) {
                    // An unreadable pack overrides nothing.
                }
            }
        }
        return null;
    }

    private static boolean outlines(Render<?> renderer) {
        try {
            Boolean on = ObfuscationReflectionHelper.getPrivateValue(Render.class, renderer, "field_188301_f");
            return on != null && on;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
