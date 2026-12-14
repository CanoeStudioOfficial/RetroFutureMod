package com.canoestudio.retrofuturethewildupdate.items;

import com.canoestudio.retrofuturecore.goat.EntityGoat;
import com.canoestudio.retrofuturecore.goat.Goats;
import com.canoestudio.retrofuturethewildupdate.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundEvent;

import javax.annotation.Nullable;
import java.util.Random;
import java.util.UUID;

public final class GoatHorns {

    private GoatHorns() {
    }

    public static ItemStack create(boolean screaming, UUID goat) {
        ItemGoatHorn horn = ItemsContent.goatHorn();
        return horn == null ? ItemStack.EMPTY : horn.create(Instrument.forGoat(screaming, goat));
    }

    @Nullable
    public static EntityItem drop(EntityLivingBase goat, boolean screaming) {
        ItemStack stack = create(screaming, goat.getUniqueID());
        if (stack.isEmpty()) {
            return null;
        }
        Random r = goat.getRNG();
        EntityItem item = new EntityItem(goat.world, goat.posX, goat.posY, goat.posZ, stack);
        item.motionX = between(r, -0.2F, 0.2F);
        item.motionY = between(r, 0.3F, 0.7F);
        item.motionZ = between(r, -0.2F, 0.2F);
        goat.world.spawnEntity(item);
        return item;
    }

    private static double between(Random r, float min, float max) {
        return r.nextFloat() * (max - min) + min;
    }

    public static boolean snapsHorn(IBlockState state) {
        Block b = state.getBlock();
        if (b == Blocks.LOG || b == Blocks.LOG2) {
            // A log with no axis is 1.12.2's six-sided wood, which is not a natural log.
            return state.getValue(BlockLog.LOG_AXIS) != BlockLog.EnumAxis.NONE;
        }
        if (b == Blocks.STONE) {
            return state.getValue(BlockStone.VARIANT) == BlockStone.EnumType.STONE;
        }
        if (b == Blocks.PACKED_ICE || b == Blocks.IRON_ORE || b == Blocks.COAL_ORE || b == Blocks.EMERALD_ORE) {
            return true;
        }
        return b == Owners.ourBlock("mangrove_log") || (b != Blocks.AIR && b == ccBlock("copper_ore"));
    }

    @Nullable
    private static Block ccBlock(String name) {
        return Owners.present(Owners.CAVES_AND_CLIFFS) ? Owners.block(Owners.CAVES_AND_CLIFFS, name) : null;
    }

    public static final Goats.HornSnapping RULE = new Goats.HornSnapping() {
        @Override
        public boolean snapsHorn(IBlockState state) {
            return GoatHorns.snapsHorn(state);
        }

        @Override
        public boolean hornsOn() {
            return ItemsContent.goatHorn() != null;
        }

        @Override
        public void dropHorn(EntityGoat goat, boolean screaming) {
            drop(goat, screaming);
        }

        @Override
        public SoundEvent hornBreak() {
            return ItemsContent.HORN_BREAK;
        }
    };
}
