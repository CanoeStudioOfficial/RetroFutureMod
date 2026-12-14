package com.canoestudio.retrofuturecore.loot;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.LootContext;

import javax.annotation.Nullable;
import java.util.Random;

public final class LootModifierContext {

    public enum Source {
        CHEST,
        ENTITY,
        BLOCK,
        FISHING,
        OTHER
    }

    private final Source source;
    private final ResourceLocation tableId;
    private final LootContext loot;
    private final Random random;
    @Nullable
    private final BlockPos pos;
    @Nullable
    private final IBlockState state;
    private final ItemStack tool;
    private final int fortune;
    private final boolean silkTouch;

    LootModifierContext(Source source, ResourceLocation tableId, LootContext loot, Random random, @Nullable BlockPos pos,
            @Nullable IBlockState state, ItemStack tool, int fortune, boolean silkTouch) {
        this.source = source;
        this.tableId = tableId;
        this.loot = loot;
        this.random = random;
        this.pos = pos;
        this.state = state;
        this.tool = tool;
        this.fortune = fortune;
        this.silkTouch = silkTouch;
    }

    public Source source() {
        return this.source;
    }

    public ResourceLocation tableId() {
        return this.tableId;
    }

    public LootContext lootContext() {
        return this.loot;
    }

    public WorldServer world() {
        return this.loot.getWorld();
    }

    public Random random() {
        return this.random;
    }

    @Nullable
    public BlockPos pos() {
        if (this.pos != null) {
            return this.pos;
        }
        Entity e = this.loot.getLootedEntity();
        return e == null ? null : new BlockPos(e);
    }

    @Nullable
    public IBlockState blockState() {
        return this.state;
    }

    public ItemStack tool() {
        return this.tool;
    }

    @Nullable
    public Entity entity() {
        return this.loot.getLootedEntity();
    }

    @Nullable
    public EntityPlayer player() {
        Entity p = this.loot.getKillerPlayer();
        return p instanceof EntityPlayer ? (EntityPlayer) p : null;
    }

    public int fortune() {
        return this.source == Source.ENTITY ? this.loot.getLootingModifier() : this.fortune;
    }

    public boolean silkTouch() {
        return this.silkTouch;
    }

    static ItemStack rod(@Nullable EntityPlayer player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        ItemStack main = player.getHeldItemMainhand();
        if (main.getItem() instanceof ItemFishingRod || main.getItem() == Items.FISHING_ROD) {
            return main;
        }
        ItemStack off = player.getHeldItemOffhand();
        return off.getItem() instanceof ItemFishingRod ? off : main;
    }

    @Override
    public String toString() {
        return this.source + " " + this.tableId;
    }
}
