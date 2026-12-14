package com.canoestudio.retrofuturecore.pose.client;

import com.canoestudio.retrofuturecore.CoreConfig;
import com.canoestudio.retrofuturecore.pose.CoreMoves;
import com.canoestudio.retrofuturecore.pose.PoseAccess;
import com.canoestudio.retrofuturecore.pose.PoseNetwork;
import com.canoestudio.retrofuturecore.pose.Poses;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;

@SideOnly(Side.CLIENT)
public final class CrawlKey {

    private static KeyBinding key;
    private static boolean toggled;
    private static boolean sent;
    private static EntityPlayer sentFor;

    private CrawlKey() {
    }

    static void init() {
        if (key != null || Poses.standsDown()) {
            return;
        }
        key = new KeyBinding("key.retrofuturecore.crawl", KeyConflictContext.IN_GAME, Keyboard.KEY_NONE, "key.categories.retrofuturecore");
        ClientRegistry.registerKeyBinding(key);
        MinecraftForge.EVENT_BUS.register(new CrawlKey());
    }

    public static KeyBinding binding() {
        return key;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (player == null) {
            toggled = false;
            sent = false;
            sentFor = null;
            return;
        }
        boolean pressed = false;
        while (key.isPressed()) {
            pressed = !pressed;
        }
        boolean down;
        if (CoreConfig.movement.crawlKeyToggle) {
            if (pressed) {
                toggled = !toggled;
            }
            down = toggled;
        } else {
            toggled = false;
            down = key.isKeyDown();
        }
        if (!CoreMoves.serverTakesCrawlKey()) {
            toggled = false;
            down = false;
        }
        if (player != sentFor) {
            // A new player object (respawn, dimension change): start it standing, and tell the server, whose player
            // may be the same one as before.
            toggled = false;
            down = false;
            sentFor = player;
            sent = !down;
        }
        if (down != sent) {
            sent = down;
            PoseAccess.setCrawlKey(player, down);
            PoseNetwork.sendCrawlKey(down);
        }
    }
}
