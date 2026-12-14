package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiOptionsRowList;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@SideOnly(Side.CLIENT)
public final class HeaderFooterLayout {

    public static final int HEADER = 33;
    public static final int FOOTER = 33;
    public static final int ROW = 25;
    public static final int SPACING = 8;

    private static Field buttonListField;
    private static Field selectedButtonField;
    private static Method actionPerformed;

    @Nullable
    private static Attached current;

    public static volatile int frames;

    private HeaderFooterLayout() {
    }

    public static boolean active(LookArea area) {
        return VanillaRevisions.headerAndFooter(Presentation.newest(area));
    }

    public static int titleY(int header) {
        return (header - 9) / 2;
    }

    public static int footerY(GuiScreen screen) {
        return screen.height - FOOTER + (FOOTER - 20) / 2;
    }

    public static int contentsTop(GuiScreen screen, int header, int contentHeight) {
        return Math.min(header + 30, screen.height - FOOTER - contentHeight);
    }

    public static void row(int centerX, int y, GuiButton... buttons) {
        int total = SPACING * (buttons.length - 1);
        for (GuiButton b : buttons) {
            total += b.width;
        }
        int x = centerX - total / 2;
        for (GuiButton b : buttons) {
            b.x = x;
            b.y = y;
            x += b.width + SPACING;
        }
    }

    public static void footer(GuiScreen screen, GuiButton... buttons) {
        row(screen.width / 2, footerY(screen), buttons);
        attached(screen).footer = buttons.clone();
    }

    public static void fitList(GuiSlot list, GuiScreen screen) {
        list.top = HEADER;
        list.bottom = screen.height - FOOTER;
    }

    public static void title(GuiScreen screen, String title, int header) {
        titleAt(screen, title, titleY(header));
    }

    public static void titleAt(GuiScreen screen, String title, int y) {
        Attached a = attached(screen);
        a.title = title;
        a.titleY = y;
    }

    @Nullable
    public static String takeTitle(GuiScreen screen, Class<?> owner, String... fieldNames) {
        try {
            Field f = ReflectionHelper.findField(owner, fieldNames);
            Object v = f.get(screen);
            f.set(screen, "");
            return v instanceof String ? (String) v : null;
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Header and footer: {} has no title field {}", owner.getName(), java.util.Arrays.toString(fieldNames));
            return null;
        }
    }

    public static void attachRows(GuiScreen screen, List<GuiButton> buttonList, List<GuiButton> rows) {
        List<GuiButton> ordered = new ArrayList<GuiButton>(rows);
        Collections.sort(ordered, (a, b) -> a.y != b.y ? Integer.compare(a.y, b.y) : Integer.compare(a.x, b.x));
        buttonList.removeAll(ordered);
        int left = screen.width / 2 - 155;
        List<GuiOptionsRowList.Row> out = new ArrayList<GuiOptionsRowList.Row>();
        for (int i = 0; i < ordered.size(); ) {
            GuiButton a = ordered.get(i);
            GuiButton b = i + 1 < ordered.size() ? ordered.get(i + 1) : null;
            if (a.width > 150) {
                a.x = screen.width / 2 - a.width / 2;
                out.add(new ScreenRow(screen, a, null));
                i++;
            } else if (b != null && b.width <= 150 && b.y == a.y) {
                a.x = left;
                b.x = left + 160;
                out.add(new ScreenRow(screen, a, b));
                i += 2;
            } else {
                a.x = left;
                out.add(new ScreenRow(screen, a, null));
                i++;
            }
        }
        Attached at = attached(screen);
        at.rows = ordered;
        at.list = new OptionRowList(Minecraft.getMinecraft(), screen.width, screen.height, HEADER, screen.height - FOOTER, ROW, out);
    }

    @Nullable
    public static List<GuiButton> rowButtons(GuiScreen screen) {
        Attached a = current;
        return a != null && a.screen == screen && a.list != null ? a.rows : null;
    }

    @Nullable
    public static OptionRowList list(GuiScreen screen) {
        Attached a = current;
        return a != null && a.screen == screen ? a.list : null;
    }

    public static void detach(GuiScreen screen) {
        if (current != null && current.screen == screen) {
            current = null;
        }
    }

    private static Attached attached(GuiScreen screen) {
        if (current == null || current.screen != screen) {
            current = new Attached(screen);
        }
        return current;
    }

    @SuppressWarnings("unchecked")
    static List<GuiButton> buttonList(GuiScreen screen) throws IllegalAccessException {
        if (buttonListField == null) {
            buttonListField = ReflectionHelper.findField(GuiScreen.class, "buttonList", "field_146292_n");
        }
        return (List<GuiButton>) buttonListField.get(screen);
    }

    static void click(GuiScreen screen, GuiButton button) {
        Minecraft mc = Minecraft.getMinecraft();
        try {
            if (button instanceof OptionWidgets.Action) {
                button.playPressSound(mc.getSoundHandler());
                ((OptionWidgets.Action) button).action.run();
                return;
            }
            List<GuiButton> list = buttonList(screen);
            GuiScreenEvent.ActionPerformedEvent.Pre pre = new GuiScreenEvent.ActionPerformedEvent.Pre(screen, button, list);
            if (MinecraftForge.EVENT_BUS.post(pre)) {
                return;
            }
            GuiButton b = pre.getButton();
            if (selectedButtonField == null) {
                selectedButtonField = ReflectionHelper.findField(GuiScreen.class, "selectedButton", "field_146290_a");
                actionPerformed = ReflectionHelper.findMethod(GuiScreen.class, "actionPerformed", "func_146284_a", GuiButton.class);
            }
            selectedButtonField.set(screen, b);
            b.playPressSound(mc.getSoundHandler());
            actionPerformed.invoke(screen, b);
            if (screen == mc.currentScreen) {
                MinecraftForge.EVENT_BUS.post(new GuiScreenEvent.ActionPerformedEvent.Post(screen, pre.getButton(), list));
            }
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Header and footer: a list button of {} failed", screen.getClass().getName(), e);
        }
    }

    private static final class Attached {
        final GuiScreen screen;
        @Nullable
        String title;
        int titleY = titleY(HEADER);
        GuiButton[] footer = new GuiButton[0];
        @Nullable
        OptionRowList list;
        List<GuiButton> rows = Collections.emptyList();

        Attached(GuiScreen screen) {
            this.screen = screen;
        }
    }

    static final class ScreenRow extends GuiOptionsRowList.Row {
        private final GuiScreen screen;
        private final GuiButton[] buttons;

        ScreenRow(GuiScreen screen, GuiButton a, @Nullable GuiButton b) {
            super(a, b);
            this.screen = screen;
            this.buttons = b == null ? new GuiButton[] {a} : new GuiButton[] {a, b};
        }

        @Override
        public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX, int relativeY) {
            if (mouseEvent != 0) {
                return false;
            }
            Minecraft mc = Minecraft.getMinecraft();
            for (GuiButton b : this.buttons) {
                if (b.mousePressed(mc, mouseX, mouseY)) {
                    click(this.screen, b);
                    return true;
                }
            }
            return false;
        }
    }

    public static final class Events {

        @SubscribeEvent
        public void onInit(GuiScreenEvent.InitGuiEvent.Pre event) {
            detach(event.getGui());
        }

        @SubscribeEvent(priority = EventPriority.HIGH)
        public void onDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
            Attached a = current;
            GuiScreen gui = event.getGui();
            if (a == null || a.screen != gui) {
                return;
            }
            Minecraft mc = Minecraft.getMinecraft();
            if (a.list != null) {
                a.list.drawScreen(event.getMouseX(), event.getMouseY(), event.getRenderPartialTicks());
                for (GuiButton b : a.footer) {
                    b.drawButton(mc, event.getMouseX(), event.getMouseY(), event.getRenderPartialTicks());
                }
            }
            if (a.title != null) {
                gui.drawCenteredString(mc.fontRenderer, a.title, gui.width / 2, a.titleY, 0xFFFFFF);
            }
            frames++;
        }

        @SubscribeEvent
        public void onMouse(GuiScreenEvent.MouseInputEvent.Post event) {
            Attached a = current;
            if (a == null || a.screen != event.getGui() || a.list == null) {
                return;
            }
            GuiScreen gui = event.getGui();
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.currentScreen != gui) {
                return;
            }
            int x = Mouse.getEventX() * gui.width / mc.displayWidth;
            int y = gui.height - Mouse.getEventY() * gui.height / mc.displayHeight - 1;
            int button = Mouse.getEventButton();
            if (button != -1) {
                if (Mouse.getEventButtonState()) {
                    a.list.mouseClicked(x, y, button);
                } else {
                    a.list.mouseReleased(x, y, button);
                }
            }
            if (mc.currentScreen == gui && current == a) {
                a.list.handleMouseInput();
            }
        }
    }
}
