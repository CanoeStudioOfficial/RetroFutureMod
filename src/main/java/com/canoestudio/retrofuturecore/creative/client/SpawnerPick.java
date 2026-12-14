package com.canoestudio.retrofuturecore.creative.client;

import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.init.Blocks;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityList;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

@SideOnly(Side.CLIENT)
public final class SpawnerPick {

    public static final String VERSION = "1.19.3";

    public static volatile int picked;

    private SpawnerPick() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new SpawnerPick());
    }

    public static boolean active() {
        return Presentation.isAtLeast(LookArea.INVENTORY, VERSION);
    }

    public static ItemStack stack() {
        Item item = Item.getItemFromBlock(Blocks.MOB_SPAWNER);
        return new ItemStack(item);
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!active() || stack.isEmpty() || stack.getItem() != Item.getItemFromBlock(Blocks.MOB_SPAWNER)) {
            return;
        }
        List<String> lines = tooltip(stack);
        List<String> tip = event.getToolTip();
        tip.addAll(Math.min(1, tip.size()), lines);
    }

    public static List<String> tooltip(ItemStack stack) {
        List<String> out = new ArrayList<String>();
        String mob = spawnedName(stack);
        if (mob != null) {
            out.add(TextFormatting.GRAY + mob);
        } else {
            out.add("");
            out.add(TextFormatting.GRAY + I18n.format("retrofuturecore.spawner.desc1"));
            out.add(" " + TextFormatting.BLUE + I18n.format("retrofuturecore.spawner.desc2"));
        }
        return out;
    }

    @Nullable
    static String spawnedName(ItemStack stack) {
        NBTTagCompound tag = stack.getSubCompound("BlockEntityTag");
        if (tag == null || !tag.hasKey("SpawnData", 10)) {
            return null;
        }
        String id = tag.getCompoundTag("SpawnData").getString("id");
        if (id.isEmpty()) {
            return null;
        }
        String name = EntityList.getTranslationName(new ResourceLocation(id));
        return name == null ? null : I18n.format("entity." + name + ".name");
    }

    @SubscribeEvent
    public void onMouse(InputEvent.MouseInputEvent event) {
        check();
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        check();
    }

    private static void check() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null || mc.currentScreen != null || !active()) {
            return;
        }
        RayTraceResult target = mc.objectMouseOver;
        if (target == null || target.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = target.getBlockPos();
        IBlockState state = mc.world.getBlockState(pos);
        if (state.getBlock() != Blocks.MOB_SPAWNER) {
            return;
        }
        boolean pressed = false;
        while (mc.gameSettings.keyBindPickBlock.isPressed()) {
            pressed = true;
        }
        if (pressed) {
            pick(mc, mc.player, pos);
        }
    }

    static boolean pick(Minecraft mc, EntityPlayerSP player, BlockPos pos) {
        ItemStack result = stack();
        if (result.isEmpty()) {
            return false;
        }
        TileEntity te = mc.world.getTileEntity(pos);
        if (player.capabilities.isCreativeMode && GuiScreen.isCtrlKeyDown() && te != null) {
            result = mc.storeTEInStack(result, te);
        }
        picked++;
        if (player.capabilities.isCreativeMode) {
            player.inventory.setPickedItemStack(result);
            mc.playerController.sendSlotPacket(player.getHeldItem(EnumHand.MAIN_HAND), 36 + player.inventory.currentItem);
            return true;
        }
        int slot = player.inventory.getSlotFor(result);
        if (slot != -1) {
            if (net.minecraft.entity.player.InventoryPlayer.isHotbar(slot)) {
                player.inventory.currentItem = slot;
            } else {
                mc.playerController.pickItem(slot);
            }
            return true;
        }
        return false;
    }
}
