package com.canoestudio.retrofuturetrickytrials.bundle.client;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.bundle.BundleClickMessage;
import com.canoestudio.retrofuturetrickytrials.bundle.BundleClicks;
import com.canoestudio.retrofuturetrickytrials.bundle.BundleContent;
import com.canoestudio.retrofuturetrickytrials.bundle.BundleContents;
import com.canoestudio.retrofuturetrickytrials.bundle.BundleSelectMessage;
import com.canoestudio.retrofuturetrickytrials.bundle.BundleTooltipLines;
import com.canoestudio.retrofuturetrickytrials.bundle.ItemBundle;
import com.canoestudio.retrofuturetrickytrials.network.NetworkHandler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class BundleClient {

    private final boolean[] swallowRelease = new boolean[2];
    private double accumulatedScroll;
    private final Set<Slot> dragged = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean dragging;
    private GuiContainer lastGui;
    private Slot lastSlot;

    private BundleClient() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new BundleClient());
    }

    // ------------------------------------------------------------------------------------------
    // Models
    // ------------------------------------------------------------------------------------------

    @SubscribeEvent
    public void registerModels(ModelRegistryEvent event) {
        for (Map.Entry<String, ItemBundle> entry : BundleContent.BUNDLES.entrySet()) {
            String name = entry.getKey();
            ModelLoader.registerItemVariants(entry.getValue(), new ResourceLocation(RetroFutureTrickyTrials.MOD_ID, name),
                    new ResourceLocation(RetroFutureTrickyTrials.MOD_ID, name + "_open_back"),
                    new ResourceLocation(RetroFutureTrickyTrials.MOD_ID, name + "_open_front"));
            entry.getValue().setTileEntityItemStackRenderer(BundleModels.Renderer.INSTANCE);
        }
    }

    @SubscribeEvent
    public void bakeModels(ModelBakeEvent event) {
        for (Map.Entry<String, ItemBundle> entry : BundleContent.BUNDLES.entrySet()) {
            BundleModels.wrap(event.getModelRegistry(), entry.getValue(), entry.getKey());
        }
    }

    // ------------------------------------------------------------------------------------------
    // Clicks and the wheel
    // ------------------------------------------------------------------------------------------

    @SubscribeEvent
    public void mouse(GuiScreenEvent.MouseInputEvent.Pre event) {
        if (!(event.getGui() instanceof GuiContainer) || BundleContent.BUNDLES.isEmpty()) {
            return;
        }
        GuiContainer gui = (GuiContainer) event.getGui();
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null || mc.getConnection() == null) {
            return;
        }
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            if (this.scroll(gui, wheel)) {
                event.setCanceled(true);
            }
            return;
        }
        int button = Mouse.getEventButton();
        if (button != 0 && button != 1) {
            return;
        }
        if (!Mouse.getEventButtonState()) {
            if (button == 1) {
                this.endDrag();
            }
            if (this.swallowRelease[button]) {
                this.swallowRelease[button] = false;
                event.setCanceled(true);
            }
            return;
        }
        this.swallowRelease[button] = false;
        Slot slot = gui.getSlotUnderMouse();
        if (slot == null || mc.gameSettings.touchscreen || !takesBundleClicks(gui, slot)) {
            return;
        }
        if (GuiScreen.isShiftKeyDown()) {
            // A quick move: vanilla's onSlotClicked clears the pick.
            this.unselect(gui, slot);
            return;
        }
        boolean primary = button == 0;
        ItemStack carried = player.inventory.getItemStack();
        if (!primary && BundleContents.isBundle(carried) && MouseTweaksCompat.rmbDragOn(gui)) {
            // Mouse Tweaks' right drag: the press is ours, and Mouse Tweaks never sees it.
            this.endDrag();
            this.dragging = true;
            this.dragged.add(slot);
            if (BundleClicks.decide(carried, slot.getStack(), false) == BundleClicks.Outcome.BUNDLE) {
                this.play(gui, slot, false, player);
            } else if (BundleClicks.dragPacks(carried, slot, player)) {
                this.play(gui, slot, true, player);
            }
            this.swallowRelease[button] = true;
            event.setCanceled(true);
            return;
        }
        BundleClicks.Outcome outcome = BundleClicks.decide(carried, slot.getStack(), primary);
        if (outcome == BundleClicks.Outcome.UNSELECT) {
            this.unselect(gui, slot);
        } else if (outcome == BundleClicks.Outcome.BUNDLE) {
            this.play(gui, slot, primary, player);
            this.swallowRelease[button] = true;
            event.setCanceled(true);
        }
    }

    private void play(GuiContainer gui, Slot slot, boolean primary, EntityPlayerSP player) {
        BundleClicks.click(slot, primary, player);
        if (gui instanceof GuiContainerCreative) {
            player.inventoryContainer.detectAndSendChanges();
        } else {
            NetworkHandler.channel.sendToServer(new BundleClickMessage(gui.inventorySlots.windowId, slot.slotNumber, primary));
        }
    }

    private void drag(GuiContainer gui, Slot slot) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (!this.dragging) {
            return;
        }
        if (player == null || mc.getConnection() == null || !Mouse.isButtonDown(1)
                || !BundleContents.isBundle(player.inventory.getItemStack())) {
            this.endDrag();
            return;
        }
        if (slot == null || !takesBundleClicks(gui, slot) || !this.dragged.add(slot)) {
            return;
        }
        if (BundleClicks.dragPacks(player.inventory.getItemStack(), slot, player)) {
            this.play(gui, slot, true, player);
        }
    }

    private void endDrag() {
        this.dragging = false;
        this.dragged.clear();
    }

    private static boolean takesBundleClicks(GuiContainer gui, Slot slot) {
        return !(gui instanceof GuiContainerCreative) || slot.inventory instanceof InventoryPlayer;
    }

    @SubscribeEvent
    public void keyboard(GuiScreenEvent.KeyboardInputEvent.Pre event) {
        if (!(event.getGui() instanceof GuiContainer) || !Keyboard.getEventKeyState()) {
            return;
        }
        GuiContainer gui = (GuiContainer) event.getGui();
        Slot slot = gui.getSlotUnderMouse();
        if (slot == null) {
            return;
        }
        int key = Keyboard.getEventKey();
        for (KeyBinding binding : Minecraft.getMinecraft().gameSettings.keyBindsHotbar) {
            if (binding.isActiveAndMatches(key)) {
                // A hotbar swap: vanilla's onSlotClicked clears the pick.
                this.unselect(gui, slot);
                return;
            }
        }
    }

    private boolean scroll(GuiContainer gui, int wheel) {
        Slot slot = gui.getSlotUnderMouse();
        if (slot == null || !slot.getHasStack() || !BundleContents.isBundle(slot.getStack())) {
            return false;
        }
        ItemStack bundle = slot.getStack();
        int shown = BundleContents.numberOfItemsToShow(BundleContents.items(bundle).size());
        if (shown == 0) {
            return false;
        }
        // One notch is 120 in LWJGL 2 and 1 in some replacements; vanilla counts notches.
        double notches = Math.abs(wheel) >= 120 ? wheel / 120.0D : Math.signum(wheel);
        int amount = this.onMouseScroll(notches);
        if (amount != 0) {
            int current = BundleContents.selectedItem(bundle);
            int next = BundleContents.nextScrollWheelSelection(amount, current, shown);
            if (current != next) {
                this.select(gui, slot, next);
            }
        }
        return true;
    }

    private int onMouseScroll(double amount) {
        if (this.accumulatedScroll != 0.0D && Math.signum(amount) != Math.signum(this.accumulatedScroll)) {
            this.accumulatedScroll = 0.0D;
        }
        this.accumulatedScroll += amount;
        int whole = (int) this.accumulatedScroll;
        this.accumulatedScroll -= whole;
        return whole;
    }

    private void select(GuiContainer gui, Slot slot, int index) {
        ItemStack bundle = slot.getStack();
        if (index >= BundleContents.numberOfItemsToShow(BundleContents.items(bundle).size())) {
            return;
        }
        BundleContents.toggleSelectedItem(bundle, index);
        this.sendPick(gui, slot, index);
    }

    private void unselect(GuiContainer gui, Slot slot) {
        ItemStack bundle = slot.getStack();
        if (BundleContents.isBundle(bundle) && BundleContents.selectedItem(bundle) >= 0) {
            BundleContents.toggleSelectedItem(bundle, -1);
            this.sendPick(gui, slot, -1);
        }
    }

    private void sendPick(GuiContainer gui, Slot slot, int index) {
        if (gui instanceof GuiContainerCreative) {
            if (slot.inventory instanceof InventoryPlayer && Minecraft.getMinecraft().player != null) {
                Minecraft.getMinecraft().player.inventoryContainer.detectAndSendChanges();
            }
        } else if (Minecraft.getMinecraft().getConnection() != null) {
            NetworkHandler.channel.sendToServer(new BundleSelectMessage(gui.inventorySlots.windowId, slot.slotNumber, index));
        }
    }

    // ------------------------------------------------------------------------------------------
    // Hovering and the tooltip
    // ------------------------------------------------------------------------------------------

    @SubscribeEvent
    public void drawn(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (!(event.getGui() instanceof GuiContainer)) {
            return;
        }
        GuiContainer gui = (GuiContainer) event.getGui();
        Slot now = gui.getSlotUnderMouse();
        this.drag(gui, now);
        if (this.lastSlot != null && this.lastSlot != now && this.lastGui == gui) {
            this.unselect(gui, this.lastSlot);
        }
        this.lastGui = gui;
        this.lastSlot = now;
        // Vanilla's showTooltipWithItemInHand: a bundle's tooltip shows while carrying something.
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (now != null && now.getHasStack() && BundleContents.isBundle(now.getStack()) && player != null
                && !player.inventory.getItemStack().isEmpty()) {
            ItemStack bundle = now.getStack();
            GuiUtils.preItemToolTip(bundle);
            gui.drawHoveringText(gui.getItemToolTip(bundle), event.getMouseX(), event.getMouseY());
            GuiUtils.postItemToolTip();
        }
    }

    @SubscribeEvent
    public void opened(GuiOpenEvent event) {
        this.endDrag();
        if (this.lastGui != null && this.lastSlot != null && event.getGui() != this.lastGui) {
            this.unselect(this.lastGui, this.lastSlot);
        }
        if (event.getGui() != this.lastGui) {
            this.lastGui = null;
            this.lastSlot = null;
        }
    }

    @SubscribeEvent
    public void tooltip(ItemTooltipEvent event) {
        if (BundleContents.isBundle(event.getItemStack())) {
            BundleTooltip.addPlaceholders(event.getItemStack(), event.getToolTip(), Minecraft.getMinecraft().fontRenderer);
        }
    }

    @SubscribeEvent
    public void tooltipDrawn(RenderTooltipEvent.PostText event) {
        if (!BundleContents.isBundle(event.getStack())) {
            return;
        }
        // Found anywhere in a line: the screen has put gray before every line after the name.
        int i = BundleTooltipLines.firstPlaceholder(event.getLines());
        if (i >= 0) {
            // GuiUtils.drawHoveringText: 10 pixels a line, 2 more after the first.
            int top = event.getY() + i * 10 + (i >= 1 ? 2 : 0);
            BundleTooltip.render(event.getStack(), event.getX(), top, event.getWidth(), event.getFontRenderer());
        }
    }
}
