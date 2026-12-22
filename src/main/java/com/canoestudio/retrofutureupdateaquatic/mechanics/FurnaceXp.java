package com.canoestudio.retrofutureupdateaquatic.mechanics;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;

import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;

/**
 * A furnace keeps the experience of what it smelts (1.13, as 1.14.4's {@code AbstractFurnaceTileEntity.recipeAmounts}),
 * and gives all of it to the player who next takes from its output slot, however many items they take (shift-click
 * too), or drops it when the furnace is broken (current Java). Items a hopper pulls out still count. Patch P12
 * ({@code asm/FurnaceXpPatch}) calls these three hooks.
 *
 * <p>Only vanilla's own furnace ({@code TileEntityFurnace} itself): another mod's subclass (Village &amp; Pillage's
 * smoker and blast furnace smelt in their own code) keeps 1.12.2's experience on taking. What was smelted is saved in
 * the furnace's Forge data as output item and count, since 1.12.2's smelting recipes have no ids; the experience is
 * {@code FurnaceRecipes.getSmeltingExperience} of that output, rounded per output as 1.14.4 rounds per recipe.
 */
public final class FurnaceXp {

    /** In the furnace's Forge data ({@code TileEntity.getTileData}). */
    static final String KEY = "retrofutureupdateaquatic:RecipesUsed";

    private FurnaceXp() {
    }

    static boolean handles(Object inventory) {
        return ModConfig.mechanics.furnaceXp && inventory != null && inventory.getClass() == TileEntityFurnace.class;
    }

    /**
     * Replaces {@code itemstack.shrink(1)} at the end of {@code TileEntityFurnace.smeltItem}: the input is still whole,
     * so its result is the one just smelted.
     */
    public static void smelted(ItemStack input, int amount, TileEntityFurnace furnace) {
        if (handles(furnace) && furnace.getWorld() != null && !furnace.getWorld().isRemote) {
            ItemStack result = FurnaceRecipes.instance().getSmeltingResult(input);
            if (!result.isEmpty()) {
                add(furnace, result, 1);
            }
        }
        input.shrink(amount);
    }

    /** Adds {@code count} smelts that made {@code result}. */
    public static void add(TileEntity furnace, ItemStack result, int count) {
        NBTTagList list = furnace.getTileData().getTagList(KEY, Constants.NBT.TAG_COMPOUND);
        String id = String.valueOf(result.getItem().getRegistryName());
        int meta = result.getMetadata();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            if (entry.getString("id").equals(id) && entry.getInteger("Damage") == meta) {
                entry.setInteger("Count", entry.getInteger("Count") + count);
                furnace.markDirty();
                return;
            }
        }
        NBTTagCompound entry = new NBTTagCompound();
        entry.setString("id", id);
        entry.setInteger("Damage", meta);
        entry.setInteger("Count", count);
        list.appendTag(entry);
        furnace.getTileData().setTag(KEY, list);
        furnace.markDirty();
    }

    /** The experience points stored, rounded as they will be given ({@code random} decides fractions). */
    public static int stored(TileEntity furnace) {
        int points = 0;
        NBTTagList list = furnace.getTileData().getTagList(KEY, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            Item item = Item.getByNameOrId(entry.getString("id"));
            if (item != null) {
                points += round(entry.getInteger("Count"),
                        FurnaceRecipes.instance().getSmeltingExperience(new ItemStack(item, 1, entry.getInteger("Damage"))));
            }
        }
        return points;
    }

    /** Takes the stored experience out: the points to give. */
    static int take(TileEntity furnace) {
        int points = stored(furnace);
        furnace.getTileData().removeTag(KEY);
        furnace.markDirty();
        return points;
    }

    /** 1.14.4's {@code func_214003_a} rounding. */
    static int round(int count, float xp) {
        if (xp == 0.0F) {
            return 0;
        }
        if (xp < 1.0F) {
            int i = MathHelper.floor(count * xp);
            if (i < MathHelper.ceil(count * xp) && Math.random() < count * xp - i) {
                i++;
            }
            return i;
        }
        // 1.14.4 gives count points per recipe for experience of 1 or more, as 1.12.2's slot did.
        return count;
    }

    /**
     * Replaces {@code FurnaceRecipes.getSmeltingExperience(stack)} in {@code SlotFurnaceOutput.onCrafting(ItemStack)}.
     * For vanilla's furnace, gives the stored experience to the player and answers 0, so 1.12.2's own per-item orbs
     * are not spawned; otherwise 1.12.2's answer.
     */
    public static float slotExperience(FurnaceRecipes recipes, ItemStack stack, Slot slot, EntityPlayer player) {
        IInventory inventory = slot.inventory;
        if (!handles(inventory)) {
            return recipes.getSmeltingExperience(stack);
        }
        if (player != null && !player.world.isRemote) {
            spawn(player.world, player.posX, player.posY + 0.5D, player.posZ + 0.5D, take((TileEntity) inventory));
        }
        return 0.0F;
    }

    /** After {@code BlockFurnace.breakBlock} drops the furnace's items (not when it only lights or goes out). */
    public static void broken(World world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        if (!world.isRemote && handles(tile)) {
            spawn(world, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, take(tile));
        }
    }

    static void spawn(World world, double x, double y, double z, int points) {
        while (points > 0) {
            int split = EntityXPOrb.getXPSplit(points);
            points -= split;
            world.spawnEntity(new EntityXPOrb(world, x, y, z, split));
        }
    }
}
