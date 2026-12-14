package com.canoestudio.retrofuturecore.migrate;

import com.canoestudio.retrofuturecore.util.BlockStates;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class FutureMcConvert {

    private FutureMcConvert() {
    }

    public static final class Converted {
        public final IBlockState state;
        public final List<String> dropped;

        Converted(IBlockState state, List<String> dropped) {
            this.state = state;
            this.dropped = dropped;
        }
    }

    public static Map<String, String> props(IBlockState state) {
        return BlockStates.props(state);
    }

    public static Converted state(FutureMcTable.Target target, Map<String, String> props) {
        IBlockState out = target.block.getDefaultState();
        List<String> dropped = new ArrayList<String>();
        for (Map.Entry<String, String> entry : props.entrySet()) {
            String[] mapped = FutureMcTable.property(target, entry.getKey(), entry.getValue());
            if (mapped == null || target.fixed.containsKey(mapped[0])) {
                continue;
            }
            IBlockState next = BlockStates.with(out, mapped[0], mapped[1]);
            if (next == null) {
                dropped.add(entry.getKey() + "=" + entry.getValue());
            } else {
                out = next;
            }
        }
        for (Map.Entry<String, String> entry : target.fixed.entrySet()) {
            IBlockState next = BlockStates.with(out, entry.getKey(), entry.getValue());
            if (next != null) {
                out = next;
            }
        }
        return new Converted(out, dropped);
    }

    @Nullable
    @SuppressWarnings("deprecation")
    public static Map<String, String> savedProps(ResourceLocation name, int meta) {
        Block block = ForgeRegistries.BLOCKS.containsKey(name) ? ForgeRegistries.BLOCKS.getValue(name) : null;
        if (block != null && block.getRegistryName() != null && block.getRegistryName().equals(name)) {
            return props(block.getStateFromMeta(meta));
        }
        return FutureMcTable.recordedState(name.getPath(), meta);
    }

    // ------------------------------------------------------------------------------------------
    // Items
    // ------------------------------------------------------------------------------------------

    public static int item(NBTTagCompound tag) {
        int changed = 0;
        if (tag.hasKey("id", 8)) {
            ResourceLocation id = new ResourceLocation(tag.getString("id"));
            // A stand-in a removed Future MC's item loaded as becomes what it stands for.
            Item standIn = ForgeRegistries.ITEMS.containsKey(id) ? ForgeRegistries.ITEMS.getValue(id) : null;
            if (standIn instanceof StandInItem) {
                ItemStack real = ((StandInItem) standIn).real(tag.getShort("Damage"), 1);
                if (!real.isEmpty() && real.getItem().getRegistryName() != null) {
                    tag.setString("id", real.getItem().getRegistryName().toString());
                    tag.setShort("Damage", (short) real.getMetadata());
                    changed++;
                }
            }
            if (FutureMcTable.FUTURE_MC.equals(id.getNamespace())) {
                int damage = tag.getShort("Damage");
                Item target = null;
                int targetDamage = damage;

                FutureMcTable.Target block = FutureMcTable.block(id);
                if (block != null) {
                    Item blockItem = Item.getItemFromBlock(block.block);
                    if (blockItem != Items.AIR) {
                        Map<String, String> props = savedProps(id, damage & 15);
                        IBlockState state = props == null ? block.block.getDefaultState() : state(block, props).state;
                        target = blockItem;
                        targetDamage = block.block.damageDropped(state);
                    }
                }
                if (target == null) {
                    FutureMcTable.ItemTarget item = FutureMcTable.item(id, damage);
                    if (item != null) {
                        target = item.item;
                        targetDamage = item.damage;
                    }
                }
                if (target != null && target.getRegistryName() != null) {
                    tag.setString("id", target.getRegistryName().toString());
                    tag.setShort("Damage", (short) targetDamage);
                    for (FutureMcTable.Contributor contributor : FutureMcTable.contributors()) {
                        for (FutureMcTable.ItemFixer fixer : contributor.itemFixers) {
                            fixer.fix(target, tag);
                        }
                    }
                    changed++;
                }
            }
        }
        if (tag.hasKey("tag", 10)) {
            changed += nested(tag.getCompoundTag("tag"));
        }
        return changed;
    }

    private static int nested(NBTTagCompound tag) {
        int changed = 0;
        for (String key : tag.getKeySet()) {
            NBTBase value = tag.getTag(key);
            if (value instanceof NBTTagCompound) {
                NBTTagCompound compound = (NBTTagCompound) value;
                changed += isItem(compound) ? item(compound) : nested(compound);
            } else if (value instanceof NBTTagList) {
                NBTTagList list = (NBTTagList) value;
                for (int i = 0; i < list.tagCount(); i++) {
                    if (list.get(i) instanceof NBTTagCompound) {
                        NBTTagCompound compound = list.getCompoundTagAt(i);
                        changed += isItem(compound) ? item(compound) : nested(compound);
                    }
                }
            }
        }
        return changed;
    }

    private static boolean isItem(NBTTagCompound tag) {
        return tag.hasKey("id", 8) && tag.hasKey("Count");
    }

    public static ItemStack item(ItemStack stack) {
        if (stack.isEmpty()) {
            return stack;
        }
        NBTTagCompound tag = stack.writeToNBT(new NBTTagCompound());
        if (item(tag) == 0) {
            return stack;
        }
        ItemStack out = new ItemStack(tag);
        return out.isEmpty() ? stack : out;
    }

    public static boolean needsConverting(ItemStack stack) {
        return !stack.isEmpty() && item(stack.writeToNBT(new NBTTagCompound()).copy()) > 0;
    }

    // ------------------------------------------------------------------------------------------
    // Contents
    // ------------------------------------------------------------------------------------------

    public static final class Held {
        public final int slot;
        public final ItemStack stack;

        Held(int slot, ItemStack stack) {
            this.slot = slot;
            this.stack = stack;
        }
    }

    public static List<Held> contents(NBTTagCompound saved) {
        List<Held> out = new ArrayList<Held>();
        collect(saved, out, true);
        return out;
    }

    private static void collect(NBTTagCompound tag, List<Held> out, boolean root) {
        if (!root && isItem(tag)) {
            NBTTagCompound copy = tag.copy();
            item(copy);
            ItemStack stack = new ItemStack(copy);
            if (!stack.isEmpty()) {
                out.add(new Held(tag.hasKey("Slot") ? tag.getByte("Slot") & 255 : -1, stack));
            }
            return;
        }
        for (String key : tag.getKeySet()) {
            NBTBase value = tag.getTag(key);
            if (value instanceof NBTTagCompound) {
                collect((NBTTagCompound) value, out, false);
            } else if (value instanceof NBTTagList) {
                NBTTagList list = (NBTTagList) value;
                for (int i = 0; i < list.tagCount(); i++) {
                    if (list.get(i) instanceof NBTTagCompound) {
                        collect(list.getCompoundTagAt(i), out, false);
                    }
                }
            }
        }
    }

    public static int fill(@Nullable TileEntity ours, NBTTagCompound saved, List<ItemStack> leftovers) {
        String id = saved.getString("id");
        if (ours instanceof TileEntitySign) {
            NBTTagCompound tag = ours.writeToNBT(new NBTTagCompound());
            for (int i = 1; i <= 4; i++) {
                if (saved.hasKey("Text" + i, 8)) {
                    tag.setString("Text" + i, saved.getString("Text" + i));
                }
            }
            ours.readFromNBT(tag);
            return 0;
        }
        // A composter's level is in its block state. What Future MC keeps besides is its own
        // bookkeeping for the bone meal a full one gives, which a backport's gives by its level.
        if (id.endsWith(":composter")) {
            return 0;
        }

        List<FutureMcTable.ContentHandler> handlers = new ArrayList<FutureMcTable.ContentHandler>();
        for (FutureMcTable.Contributor contributor : FutureMcTable.contributors()) {
            handlers.addAll(contributor.contentHandlers);
        }

        int placed = 0;
        for (Held held : contents(saved)) {
            ItemStack stack = held.stack;
            ItemStack rest = null;
            if (ours != null) {
                for (FutureMcTable.ContentHandler handler : handlers) {
                    rest = handler.put(ours, stack);
                    if (rest != null) {
                        break;
                    }
                }
            }
            if (rest != null) {
                stack = rest;
            } else if (ours instanceof IInventory) {
                stack = insert((IInventory) ours, held.slot, stack);
            }
            if (stack.isEmpty()) {
                placed++;
            } else {
                leftovers.add(stack);
            }
        }
        if (ours != null) {
            ours.markDirty();
        }
        return placed;
    }

    private static ItemStack insert(IInventory inventory, int slot, ItemStack stack) {
        if (slot >= 0 && slot < inventory.getSizeInventory() && inventory.getStackInSlot(slot).isEmpty()) {
            inventory.setInventorySlotContents(slot, stack);
            return ItemStack.EMPTY;
        }
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            if (inventory.getStackInSlot(i).isEmpty() && inventory.isItemValidForSlot(i, stack)) {
                inventory.setInventorySlotContents(i, stack);
                return ItemStack.EMPTY;
            }
        }
        return stack;
    }
}
