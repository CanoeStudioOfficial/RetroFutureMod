package com.canoestudio.retrofuturetrailsandtales.presentation1205.client;

import com.google.common.collect.ImmutableList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.toasts.GuiToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * This stream's system toasts. With RetroFutureCore 1.4.5 or later they go to Core's {@code SystemToasts}, the family's
 * one drawer (the same toast in Core's slots, with the newest installed version's look); with Core 1.4.4 this class
 * draws them itself, as below.
 *
 * <p>1.20.6's {@code SystemToast} for this stream's toasts: as wide as its text (at least 160), the background drawn in
 * rows from the 160 by 32 system toast, yellow title (or the title's own color) and white message, shown 5 seconds (10
 * for low disk space), and {@code addOrUpdate} restarting a shown toast with new text.
 *
 * <p>1.12.2's toast list slides every toast in and out by 160 pixels; a wider toast moves itself the rest of the way,
 * so it slides by its own width as 1.20.6's {@code ToastComponent} does. 1.12.2 has no Notification Time option, so the
 * time is 1.20.6's default.
 */
@SideOnly(Side.CLIENT)
public final class SystemToast1205 implements IToast, SystemToastView {

    /** 1.20.6's {@code SystemToast.SystemToastId}s this stream shows. */
    public enum Id {
        WORLD_BACKUP(5000L),
        LOW_DISK_SPACE(10000L),
        CHUNK_LOAD_FAILURE(5000L),
        CHUNK_SAVE_FAILURE(5000L);

        final long displayTime;

        Id(long displayTime) {
            this.displayTime = displayTime;
        }
    }

    private static final int SLIDE = 600;

    private final Id id;
    private String title;
    private List<String> messageLines;
    private final int width;
    private long lastChanged;
    private boolean changed;
    private long shownAt = -1L;
    private long hiddenAt = -1L;
    private boolean hiding;

    public SystemToast1205(Id id, String title, @Nullable String message) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        this.id = id;
        this.title = title;
        this.messageLines = lines(message);
        this.width = Math.max(160, 30 + Math.max(font.getStringWidth(title), message == null ? 0 : font.getStringWidth(message)));
    }

    private static List<String> lines(@Nullable String message) {
        return message == null ? ImmutableList.<String>of() : ImmutableList.of(message);
    }

    @Override
    public int width() {
        return this.width;
    }

    @Override
    public int height() {
        return 20 + Math.max(this.messageLines.size(), 1) * 12;
    }

    @Override
    public String title() {
        return this.title;
    }

    @Nullable
    @Override
    public String message() {
        return this.messageLines.isEmpty() ? null : this.messageLines.get(0);
    }

    @Override
    public Visibility draw(GuiToast gui, long delta) {
        long now = Minecraft.getSystemTime();
        if (this.shownAt < 0L) {
            this.shownAt = now;
        }
        if (this.changed) {
            this.lastChanged = delta;
            this.changed = false;
        }
        // GuiToast's own slide (ToastInstance.getVisibility), so the extra offset follows it.
        float f = MathHelper.clamp((float) (now - (this.hiding ? this.hiddenAt : this.shownAt)) / SLIDE, 0.0F, 1.0F);
        float shown = this.hiding ? 1.0F - f * f : f * f;
        GlStateManager.translate(-(this.width - 160) * shown, 0.0F, 0.0F);

        gui.getMinecraft().getTextureManager().bindTexture(TEXTURE_TOASTS);
        GlStateManager.color(1.0F, 1.0F, 1.0F);
        int w = this.width;
        int h = this.height();
        if (w == 160 && this.messageLines.size() <= 1) {
            gui.drawTexturedModalRect(0, 0, 0, 64, 160, h);
        } else {
            int bottom = Math.min(4, h - 28);
            row(gui, w, 0, 0, 28);
            for (int y = 28; y < h - bottom; y += 10) {
                row(gui, w, 16, y, Math.min(16, h - y - bottom));
            }
            row(gui, w, 32 - bottom, h - bottom, bottom);
        }

        FontRenderer font = gui.getMinecraft().fontRenderer;
        if (this.messageLines.isEmpty()) {
            font.drawString(this.title, 18, 12, -256);
        } else {
            font.drawString(this.title, 18, 7, -256);
            for (int i = 0; i < this.messageLines.size(); i++) {
                font.drawString(this.messageLines.get(i), 18, 18 + i * 12, -1);
            }
        }

        Visibility visibility = delta - this.lastChanged < this.id.displayTime ? Visibility.SHOW : Visibility.HIDE;
        boolean hide = visibility == Visibility.HIDE;
        if (hide != this.hiding) {
            // GuiToast restarts its animation this frame: animationTime = now - (1 - visibility) * 600.
            long start = now - (long) (int) ((1.0F - shown) * SLIDE);
            if (hide) {
                this.hiddenAt = start;
            } else {
                this.shownAt = start;
            }
            this.hiding = hide;
        }
        return visibility;
    }

    /** 1.20.6's {@code renderBackgroundRow}: a row of the 160 by 32 sprite at v, stretched to w by 64-wide tiles. */
    private static void row(GuiToast gui, int w, int v, int y, int h) {
        int left = v == 0 ? 20 : 5;
        int right = Math.min(60, w - left);
        gui.drawTexturedModalRect(0, y, 0, 64 + v, left, h);
        for (int x = left; x < w - right; x += 64) {
            gui.drawTexturedModalRect(x, y, 32, 64 + v, Math.min(64, w - x - right), h);
        }
        gui.drawTexturedModalRect(w - right, y, 160 - right, 64 + v, right, h);
    }

    public void reset(String title, @Nullable String message) {
        this.title = title;
        this.messageLines = lines(message);
        this.changed = true;
    }

    @Override
    public Id getType() {
        return this.id;
    }

    /** 1.20.6's {@code SystemToast.add}: Core's drawer when it has one. */
    public static void add(Minecraft mc, Id id, String title, @Nullable String message) {
        if (!CoreDrawer.call("add", id, title, message)) {
            mc.getToastGui().add(new SystemToast1205(id, title, message));
        }
    }

    /** 1.20.6's {@code SystemToast.addOrUpdate}: Core's drawer when it has one. */
    public static void addOrUpdate(GuiToast toasts, Id id, String title, @Nullable String message) {
        if (CoreDrawer.call("addOrUpdate", id, title, message)) {
            return;
        }
        SystemToast1205 toast = toasts.getToast(SystemToast1205.class, id);
        if (toast == null) {
            toasts.add(new SystemToast1205(id, title, message));
        } else {
            toast.reset(title, message);
        }
    }

    /** @return the shown or waiting toast of this id, in Core's drawer or 1.12.2's toast list, or null */
    @Nullable
    public static SystemToastView find(Minecraft mc, Id id) {
        SystemToastView core = CoreDrawer.find(id);
        return core != null ? core : mc.getToastGui().getToast(SystemToast1205.class, id);
    }

    /** Clears every toast, Core's system toasts too. */
    public static void clear(Minecraft mc) {
        mc.getToastGui().clear();
        CoreDrawer.call("clear", null, null, null);
    }

    /** @return true when RetroFutureCore draws the toasts (1.4.5 or later) */
    public static boolean coreDraws() {
        return CoreDrawer.CORE != null;
    }

    /**
     * Core 1.4.5's {@code presentation.client.SystemToasts}, reached by reflection so this mod still runs on Core 1.4.4,
     * which has no toast ids. Each of this stream's ids is one of Core's by name.
     */
    private static final class CoreDrawer {
        static final Class<?> CORE;
        static final Method ADD;
        static final Method ADD_OR_UPDATE;
        static final Method GET;
        static final Method CLEAR;
        static final Map<Id, Object> IDS = new EnumMap<Id, Object>(Id.class);

        static {
            Class<?> core = null;
            Method add = null;
            Method update = null;
            Method get = null;
            Method clear = null;
            try {
                Class<?> c = Class.forName("com.canoestudio.retrofuturecore.presentation.client.SystemToasts");
                Class<?> id = Class.forName("com.canoestudio.retrofuturecore.presentation.client.SystemToasts$Id");
                add = c.getMethod("add", id, String.class, String.class);
                update = c.getMethod("addOrUpdate", id, String.class, String.class);
                get = c.getMethod("get", id);
                clear = c.getMethod("clear");
                for (Id i : Id.values()) {
                    IDS.put(i, id.getField(i.name()).get(null));
                }
                core = c;
            } catch (ReflectiveOperationException | LinkageError e) {
                // Core 1.4.4: this class draws the toasts.
            }
            CORE = core;
            ADD = add;
            ADD_OR_UPDATE = update;
            GET = get;
            CLEAR = clear;
        }

        /** @return true when Core took the call */
        static boolean call(String what, @Nullable Id id, @Nullable String title, @Nullable String message) {
            if (CORE == null) {
                return false;
            }
            try {
                if ("clear".equals(what)) {
                    CLEAR.invoke(null);
                } else {
                    ("add".equals(what) ? ADD : ADD_OR_UPDATE).invoke(null, IDS.get(id), title, message);
                }
                return true;
            } catch (ReflectiveOperationException e) {
                return false;
            }
        }

        @Nullable
        static SystemToastView find(Id id) {
            if (CORE == null) {
                return null;
            }
            final Object t;
            try {
                t = GET.invoke(null, IDS.get(id));
            } catch (ReflectiveOperationException e) {
                return null;
            }
            if (t == null) {
                return null;
            }
            return new SystemToastView() {
                @Override
                public String title() {
                    return (String) read("title");
                }

                @Override
                public String message() {
                    return (String) read("message");
                }

                @Override
                public int width() {
                    return (Integer) read("width");
                }

                @Override
                public int height() {
                    return (Integer) read("height");
                }

                private Object read(String name) {
                    try {
                        return t.getClass().getMethod(name).invoke(t);
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                }
            };
        }
    }
}
