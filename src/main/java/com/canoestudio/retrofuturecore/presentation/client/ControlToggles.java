package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.option.CycleOption;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ControlToggles {

    private boolean attack;
    private boolean use;

    public static volatile int toggles;

    @SubscribeEvent
    public void mouse(InputEvent.MouseInputEvent event) {
        if (org.lwjgl.input.Mouse.getEventButtonState()) {
            press(org.lwjgl.input.Mouse.getEventButton() - 100);
        }
    }

    @SubscribeEvent
    public void key(InputEvent.KeyInputEvent event) {
        if (org.lwjgl.input.Keyboard.getEventKeyState() && !org.lwjgl.input.Keyboard.isRepeatEvent()) {
            press(org.lwjgl.input.Keyboard.getEventKey());
        }
    }

    private void press(int code) {
        Minecraft mc = Minecraft.getMinecraft();
        if (on(Presentation.TOGGLE_ATTACK) && mc.gameSettings.keyBindAttack.getKeyCode() == code) {
            this.attack = !this.attack;
            toggles++;
        }
        if (on(Presentation.TOGGLE_USE) && mc.gameSettings.keyBindUseItem.getKeyCode() == code) {
            this.use = !this.use;
            toggles++;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null || mc.player == null) {
            this.attack = false;
            this.use = false;
            return;
        }
        hold(mc.gameSettings.keyBindAttack, on(Presentation.TOGGLE_ATTACK) && this.attack);
        hold(mc.gameSettings.keyBindUseItem, on(Presentation.TOGGLE_USE) && this.use);
    }

    private static void hold(KeyBinding key, boolean held) {
        if (held) {
            KeyBinding.setKeyBindState(key.getKeyCode(), true);
        }
    }

    private static boolean on(CycleOption option) {
        return option.isShown() && "toggle".equals(option.get());
    }
}
