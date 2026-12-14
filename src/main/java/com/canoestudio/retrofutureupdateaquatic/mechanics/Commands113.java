package com.canoestudio.retrofutureupdateaquatic.mechanics;

import net.minecraft.command.CommandException;
import net.minecraft.command.CommandGive;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.CommandTime;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;

import javax.annotation.Nullable;
import java.util.List;

public final class Commands113 {

    private Commands113() {
    }

    public static void register(FMLServerStartingEvent event) {
        if (!Loader.isModLoaded("retrofuturegamedrops")) {
            event.registerServerCommand(new Time());
        }
        event.registerServerCommand(new Give());
    }

    public static final class Time extends CommandTime {
        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            if (args.length >= 2 && "set".equals(args[0])) {
                if ("noon".equals(args[1])) {
                    args[1] = "6000";
                } else if ("midnight".equals(args[1])) {
                    args[1] = "18000";
                }
            }
            super.execute(server, sender, args);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos) {
            if (args.length == 2 && "set".equals(args[0])) {
                return getListOfStringsMatchingLastWord(args, "day", "noon", "night", "midnight");
            }
            return super.getTabCompletions(server, sender, args, targetPos);
        }
    }

    public static final class Give extends CommandGive {
        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            if (args.length < 2) {
                throw new WrongUsageException("commands.give.usage");
            }
            List<EntityPlayerMP> players = getPlayers(server, sender, args[0]);
            Item item = getItemByText(sender, args[1]);
            int meta = args.length >= 4 ? parseInt(args[3]) : 0;
            NBTTagCompound tag = null;
            if (args.length >= 5) {
                try {
                    tag = JsonToNBT.getTagFromJson(buildString(args, 4));
                } catch (NBTException e) {
                    throw new CommandException("commands.give.tagError", e.getMessage());
                }
            }
            ItemStack shown = new ItemStack(item, 1, meta);
            if (tag != null) {
                shown.setTagCompound(tag.copy());
            }
            int count = checkCount(shown, args.length >= 3 ? parseInt(args[2], 1) : 1);
            int given = 0;
            for (EntityPlayer player : players) {
                given += giveTo(player, item, count, meta, tag);
            }
            sender.setCommandStat(CommandResultStats.Type.AFFECTED_ITEMS, given);
            // 26.3's (and 1.13's) one message for every target: "Gave %s %s to %s" or "... to %s players".
            if (players.size() == 1) {
                notifyCommandListener(sender, this, "commands.give.success.single", count, shown.getTextComponent(), players.get(0).getDisplayName());
            } else {
                notifyCommandListener(sender, this, "commands.give.success.multiple", count, shown.getTextComponent(), players.size());
            }
        }

        @Override
        public boolean isUsernameIndex(String[] args, int index) {
            return false;
        }

        public static int giveTo(EntityPlayer player, Item item, int count, int meta, @Nullable NBTTagCompound tag) {
            int max = new ItemStack(item).getMaxStackSize();
            int given = 0;
            for (int left = count; left > 0; ) {
                int n = Math.min(max, left);
                left -= n;
                ItemStack stack = new ItemStack(item, n, meta);
                if (tag != null) {
                    stack.setTagCompound(tag.copy());
                }
                boolean added = player.inventory.addItemStackToInventory(stack);
                if (added && stack.isEmpty()) {
                    given += n;
                    stack.setCount(1);
                    EntityItem fake = player.dropItem(stack, false);
                    if (fake != null) {
                        fake.makeFakeItem();
                    }
                    player.world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.2F,
                            ((player.getRNG().nextFloat() - player.getRNG().nextFloat()) * 0.7F + 1.0F) * 2.0F);
                    player.inventoryContainer.detectAndSendChanges();
                } else {
                    given += n - stack.getCount();
                    EntityItem dropped = player.dropItem(stack, false);
                    if (dropped != null) {
                        dropped.setNoPickupDelay();
                        dropped.setOwner(player.getName());
                    }
                }
            }
            return given;
        }

        public static int checkCount(ItemStack shown, int count) throws CommandException {
            if (count > limit(shown.getItem())) {
                throw new CommandException("commands.give.failed.toomanyitems", limit(shown.getItem()), shown.getTextComponent());
            }
            return count;
        }

        public static int limit(Item item) {
            return new ItemStack(item).getMaxStackSize() * 100;
        }
    }
}
