package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.command.SeedCommand;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class CopyClick {

    public static volatile String lastCopied;

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onChat(ClientChatEvent event) {
        String msg = event.getMessage();
        if (msg != null && msg.startsWith(SeedCommand.COPY)) {
            String text = msg.substring(SeedCommand.COPY.length());
            GuiScreen.setClipboardString(text);
            lastCopied = text;
            event.setMessage("");
        }
    }

    @SubscribeEvent
    public void onMouse(net.minecraftforge.client.event.GuiScreenEvent.MouseInputEvent.Pre event) {
        net.minecraft.util.text.event.ClickEvent.Action copy = com.canoestudio.retrofuturecore.presentation.CopyToClipboard.ACTION;
        if (copy == null || !(event.getGui() instanceof net.minecraft.client.gui.GuiChat) || org.lwjgl.input.Mouse.getEventButton() != 0
                || !org.lwjgl.input.Mouse.getEventButtonState() || GuiScreen.isShiftKeyDown()) {
            return;
        }
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        net.minecraft.util.text.ITextComponent clicked = mc.ingameGUI.getChatGUI().getChatComponent(org.lwjgl.input.Mouse.getX(),
                org.lwjgl.input.Mouse.getY());
        String text = copied(clicked, copy);
        if (text != null) {
            GuiScreen.setClipboardString(text);
            lastCopied = text;
            event.setCanceled(true);
        }
    }

    public static String copied(net.minecraft.util.text.ITextComponent component, net.minecraft.util.text.event.ClickEvent.Action copy) {
        if (component == null || copy == null) {
            return null;
        }
        net.minecraft.util.text.event.ClickEvent click = component.getStyle().getClickEvent();
        return click != null && click.getAction() == copy ? click.getValue() : null;
    }
}
