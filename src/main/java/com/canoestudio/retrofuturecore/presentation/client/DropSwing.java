package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.EnumHand;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

@SideOnly(Side.CLIENT)
public final class DropSwing {

    public static volatile int swings;

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (Keyboard.getEventKeyState()) {
            dropKey(Keyboard.getEventKey());
        }
    }

    @SubscribeEvent
    public void onMouse(InputEvent.MouseInputEvent event) {
        int button = Mouse.getEventButton();
        if (button >= 0 && Mouse.getEventButtonState()) {
            dropKey(button - 100);
        }
    }

    private static void dropKey(int keyCode) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null || mc.currentScreen != null || player.isSpectator() || !VanillaRevisions.dropKeySwing()
                || !mc.gameSettings.keyBindDrop.isActiveAndMatches(keyCode) || player.getHeldItemMainhand().isEmpty()) {
            return;
        }
        swing(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public void onToss(ItemTossEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.getPlayer() != mc.player || !event.getPlayer().world.isRemote || !VanillaRevisions.everyDropSwings()) {
            return;
        }
        swing(mc.player);
    }

    private static void swing(EntityPlayerSP player) {
        player.swingArm(EnumHand.MAIN_HAND);
        swings++;
    }
}
