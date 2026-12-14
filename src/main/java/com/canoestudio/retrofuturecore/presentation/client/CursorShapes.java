package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.versions.Look121;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiEnchantment;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID, value = Side.CLIENT)
public final class CursorShapes {

    public enum Shape {
        ARROW(0x36001, 32512),
        IBEAM(0x36002, 32513),
        CROSSHAIR(0x36003, 32515),
        POINTING_HAND(0x36004, 32649),
        RESIZE_EW(0x36005, 32644),
        RESIZE_NS(0x36006, 32645),
        RESIZE_ALL(0x36009, 32646),
        NOT_ALLOWED(0x3600A, 32648);

        final int glfw;
        final int windows;

        Shape(int glfw, int windows) {
            this.glfw = glfw;
            this.windows = windows;
        }
    }

    private static Shape pending = Shape.ARROW;
    private static boolean asking;
    private static Shape current = Shape.ARROW;

    public static volatile Shape lastFrame = Shape.ARROW;
    public static volatile int changes;

    private CursorShapes() {
    }

    public static boolean enabled() {
        return Look121.ALLOW_CURSOR_CHANGES.isShown() && Look121.ALLOW_CURSOR_CHANGES.get();
    }

    public static void request(Shape shape) {
        if (asking) {
            pending = shape;
        }
    }

    public static Shape current() {
        return current;
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            beginFrame(enabled());
        } else {
            endFrame();
        }
    }

    public static void beginFrame(boolean ask) {
        pending = Shape.ARROW;
        asking = ask;
    }

    public static void endFrame() {
        Shape shape = asking ? pending : Shape.ARROW;
        asking = false;
        lastFrame = shape;
        select(shape);
    }

    static void select(Shape shape) {
        if (shape != current && CursorBackend.select(shape)) {
            current = shape;
            changes++;
        }
    }

    public static void reset() {
        pending = Shape.ARROW;
        select(Shape.ARROW);
    }

    // ---- P92's hooks ----

    public static void button(Object self, int mouseX, int mouseY) {
        if (!asking || !(self instanceof GuiButton)) {
            return;
        }
        GuiButton b = (GuiButton) self;
        Shape shape = buttonShape(b, mouseX, mouseY);
        if (shape != null) {
            pending = shape;
        }
    }

    public static Shape buttonShape(GuiButton b, int mouseX, int mouseY) {
        if (!b.visible || mouseX < b.x || mouseY < b.y || mouseX >= b.x + b.width || mouseY >= b.y + b.height) {
            return null;
        }
        if (b instanceof net.minecraft.client.gui.recipebook.GuiButtonRecipe
                || b instanceof net.minecraft.client.gui.recipebook.GuiButtonRecipeTab && ((net.minecraft.client.gui.recipebook.GuiButtonRecipeTab) b).isStateTriggered()) {
            return null;
        }
        if (b.getClass().getName().startsWith("net.minecraft.client.gui.recipebook.GuiRecipeOverlay")) {
            return null;
        }
        if (!b.enabled) {
            return Shape.NOT_ALLOWED;
        }
        return Boolean.TRUE.equals(sliderDragging(b)) ? Shape.RESIZE_EW : Shape.POINTING_HAND;
    }

    public static void textField(GuiTextField field, boolean editable) {
        if (!asking || !field.getVisible()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        GuiScreen screen = mc.currentScreen;
        if (screen == null) {
            return;
        }
        int mouseX = Mouse.getX() * screen.width / mc.displayWidth;
        int mouseY = screen.height - Mouse.getY() * screen.height / mc.displayHeight - 1;
        if (mouseX >= field.x && mouseY >= field.y && mouseX < field.x + field.width && mouseY < field.y + field.height) {
            pending = editable ? Shape.IBEAM : Shape.NOT_ALLOWED;
        }
    }

    public static void list(GuiSlot list, boolean visible, int mouseX, int mouseY, int barX, int initialClickY, float scrollMultiplier) {
        if (!asking || !visible || list.getMaxScroll() <= 0) {
            return;
        }
        if (mouseX >= barX && mouseX <= barX + 6 && mouseY >= list.top && mouseY < list.bottom) {
            pending = initialClickY >= 0 && scrollMultiplier < 0.0F ? Shape.RESIZE_NS : Shape.POINTING_HAND;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDrawScreen(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (!asking) {
            return;
        }
        GuiScreen screen = event.getGui();
        int mouseX = event.getMouseX();
        int mouseY = event.getMouseY();
        try {
            if (screen instanceof GuiChat) {
                ITextComponent c = Minecraft.getMinecraft().ingameGUI.getChatGUI().getChatComponent(Mouse.getX(), Mouse.getY());
                if (c != null && clickable(c.getStyle(), GuiScreen.isShiftKeyDown())) {
                    pending = Shape.POINTING_HAND;
                }
            } else if (screen instanceof GuiScreenBook) {
                ITextComponent c = ((GuiScreenBook) screen).getClickedComponentAt(mouseX, mouseY);
                if (c != null && clickable(c.getStyle(), false)) {
                    pending = Shape.POINTING_HAND;
                }
            } else if (screen instanceof GuiContainerCreative) {
                creative((GuiContainerCreative) screen, mouseX, mouseY);
            } else if (screen instanceof GuiEnchantment) {
                enchanting((GuiEnchantment) screen, mouseX, mouseY);
            }
        } catch (RuntimeException e) {
            // Another mod's screen in a vanilla class's place: leave this frame's cursor as it is.
        }
    }

    static boolean clickable(Style style, boolean insertions) {
        return style.getClickEvent() != null || insertions && style.getInsertion() != null;
    }

    private static Method overTab;
    private static Field scrolling;
    private static boolean creativeFailed;

    private static void creative(GuiContainerCreative screen, int mouseX, int mouseY) {
        if (creativeFailed) {
            return;
        }
        try {
            if (overTab == null) {
                overTab = net.minecraftforge.fml.relauncher.ReflectionHelper.findMethod(GuiContainerCreative.class, "isMouseOverTab",
                        "func_147049_a", CreativeTabs.class, int.class, int.class);
                scrolling = net.minecraftforge.fml.relauncher.ReflectionHelper.findField(GuiContainerCreative.class, "isScrolling", "field_147066_y");
            }
            int selected = screen.getSelectedTabIndex();
            for (CreativeTabs tab : CreativeTabs.CREATIVE_TAB_ARRAY) {
                if (tab != null && tab.getIndex() != selected && (Boolean) overTab.invoke(screen, tab, mouseX, mouseY)) {
                    pending = Shape.POINTING_HAND;
                    return;
                }
            }
            CreativeTabs tab = selected >= 0 && selected < CreativeTabs.CREATIVE_TAB_ARRAY.length ? CreativeTabs.CREATIVE_TAB_ARRAY[selected] : null;
            if (tab == null || tab == CreativeTabs.INVENTORY || !tab.hasScrollbar()) {
                return;
            }
            int x = screen.getGuiLeft() + 175;
            int y = screen.getGuiTop() + 18;
            if (mouseX >= x && mouseY >= y && mouseX < x + 14 && mouseY < y + 112) {
                boolean canScroll = ((GuiContainerCreative.ContainerCreative) screen.inventorySlots).canScroll();
                pending = !canScroll ? Shape.NOT_ALLOWED : scrolling.getBoolean(screen) ? Shape.RESIZE_NS : Shape.POINTING_HAND;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            creativeFailed = true;
            RetroFutureCore.LOGGER.warn("Cursor shapes: the creative menu's tabs are not reachable ({}); they keep the arrow", e.toString());
        }
    }

    private static void enchanting(GuiEnchantment screen, int mouseX, int mouseY) {
        ContainerEnchantment container = (ContainerEnchantment) screen.inventorySlots;
        net.minecraft.entity.player.EntityPlayer player = Minecraft.getMinecraft().player;
        if (player == null) {
            return;
        }
        int lapis = container.getLapisAmount();
        for (int i = 0; i < 3; i++) {
            int levels = container.enchantLevels[i];
            if (levels == 0 || container.enchantClue[i] == -1
                    || (lapis < i + 1 || player.experienceLevel < levels) && !player.capabilities.isCreativeMode) {
                continue;
            }
            int dx = mouseX - (screen.getGuiLeft() + 60);
            int dy = mouseY - (screen.getGuiTop() + 14 + 19 * i);
            if (dx >= 0 && dy >= 0 && dx < 108 && dy < 19) {
                pending = Shape.POINTING_HAND;
            }
        }
    }

    // ---- sliders ----

    private static final ClassValue<Field> DRAGGING = new ClassValue<Field>() {
        @Override
        protected Field computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != GuiButton.class && c != Object.class; c = c.getSuperclass()) {
                for (String name : new String[] {"dragging", "field_146135_o", "isMouseDown", "field_175228_o"}) {
                    try {
                        Field f = c.getDeclaredField(name);
                        if (f.getType() == boolean.class) {
                            f.setAccessible(true);
                            return f;
                        }
                    } catch (NoSuchFieldException | SecurityException e) {
                        // Not this class.
                    }
                }
            }
            return null;
        }
    };

    static Boolean sliderDragging(GuiButton b) {
        Field f = DRAGGING.get(b.getClass());
        if (f == null) {
            return null;
        }
        try {
            return f.getBoolean(b);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    public static String backend() {
        return CursorBackend.describe();
    }
}
