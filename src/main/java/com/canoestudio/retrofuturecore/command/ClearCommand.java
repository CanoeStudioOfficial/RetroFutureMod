package com.canoestudio.retrofuturecore.command;

import net.minecraft.command.CommandClearInventory;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;

import java.util.Collections;
import java.util.List;

public final class ClearCommand extends CommandClearInventory {

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return false;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        List<EntityPlayerMP> players = args.length == 0 ? Collections.singletonList(Args.self(sender)) : Args.players(server, sender, args[0]);
        Item item = null;
        if (args.length >= 2) {
            item = Item.REGISTRY.getObject(id(args[1]));
            if (item == null || item == net.minecraft.init.Items.AIR && !"air".equals(id(args[1]).getPath())) {
                throw new CommandException("argument.item.id.invalid", args[1]);
            }
        }
        int data = args.length >= 3 ? parseInt(args[2], -1) : -1;
        int maxCount = args.length >= 4 ? parseInt(args[3], -1) : -1;
        NBTTagCompound tag = null;
        if (args.length >= 5) {
            try {
                tag = JsonToNBT.getTagFromJson(buildString(args, 4));
            } catch (NBTException e) {
                throw new CommandException("commands.clear.tagError", e.getMessage());
            }
        }
        boolean counting = maxCount == 0;
        Responses<EntityPlayerMP> tracker = new Responses<EntityPlayerMP>();
        for (EntityPlayerMP player : players) {
            int n = player.inventory.clearMatchingItems(item, data, maxCount, tag);
            if (!counting) {
                player.inventoryContainer.detectAndSendChanges();
                if (!player.capabilities.isCreativeMode) {
                    player.updateHeldItem();
                }
            }
            tracker.track(player, n);
        }
        sender.setCommandStat(CommandResultStats.Type.AFFECTED_ITEMS, tracker.total());
        if (tracker.total() == 0) {
            EntityPlayerMP one = tracker.single(true);
            throw one != null ? new CommandException("clear.failed.single", one.getDisplayName())
                    : new CommandException("clear.failed.multiple", tracker.count(true));
        }
        int total = tracker.total();
        String key = counting ? "commands.clear.test" : "commands.clear.success";
        tracker.send(sender, this, null, true, key + ".single", key + ".multiple", who -> new Object[] {total, who});
    }

    private static ResourceLocation id(String word) {
        int colon = word.indexOf(':');
        return colon < 0 ? new ResourceLocation("minecraft", word) : new ResourceLocation(word.substring(0, colon), word.substring(colon + 1));
    }
}
