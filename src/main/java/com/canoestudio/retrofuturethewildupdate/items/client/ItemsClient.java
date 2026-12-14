package com.canoestudio.retrofuturethewildupdate.items.client;

import com.canoestudio.retrofuturethewildupdate.items.EnchantmentSwiftSneak;
import com.canoestudio.retrofuturethewildupdate.items.ItemsContent;
import com.canoestudio.retrofuturethewildupdate.items.LastDeathLocation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.Item;
import net.minecraft.util.MovementInput;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

public final class ItemsClient {

    private ItemsClient() {
    }

    public static void init() {
        if (!ItemsContent.enabled()) {
            return;
        }
        MinecraftForge.EVENT_BUS.register(new ItemsClient());
        LastDeathLocation.Handler.client = where -> Minecraft.getMinecraft().addScheduledTask(() -> RecoveryCompassAngle.lastDeath = where);
    }

    @SubscribeEvent
    public void models(ModelRegistryEvent event) {
        Item compass = ItemsContent.recoveryCompass();
        if (compass != null) {
            compass.addPropertyOverride(new ResourceLocation("angle"), new RecoveryCompassAngle());
        }
        Item horn = ItemsContent.goatHorn();
        if (horn != null) {
            // 1.19's "tooting": 1 while this very stack is in use.
            horn.addPropertyOverride(new ResourceLocation("tooting"), (stack, world, entity) ->
                    entity != null && entity.isHandActive() && entity.getActiveItemStack() == stack ? 1.0F : 0.0F);
        }
    }

    @SubscribeEvent
    public void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        RecoveryCompassAngle.lastDeath = null;
    }

    @SubscribeEvent
    public void input(InputUpdateEvent event) {
        MovementInput input = event.getMovementInput();
        EnchantmentSwiftSneak swiftSneak = ItemsContent.swiftSneak();
        if (!input.sneak || swiftSneak == null || !(event.getEntityPlayer() instanceof EntityPlayerSP)) {
            return;
        }
        float speed = EnchantmentSwiftSneak.sneakSpeed(swiftSneak, event.getEntityPlayer());
        float scale = speed / EnchantmentSwiftSneak.BASE;
        input.moveStrafe *= scale;
        input.moveForward *= scale;
    }
}
