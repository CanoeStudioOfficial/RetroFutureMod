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

/**
 * Goat horns from goats.
 *
 * <h2>For any goat (the API)</h2>
 * {@link #create} is 1.19's {@code Goat.createHorn}: a regular goat's horn is one of the four regular
 * instruments, a screaming goat's one of the four screaming ones, the same one every time for one goat (seeded
 * by its UUID). {@link #drop} throws it as 1.19's {@code dropHorn} does. This is the supplier side of
 * {@code docs/CORE_REQUESTS.md} request 6; a goat that knows nothing of this mod can also make the stack by name:
 * {@code retrofuturethewildupdate:goat_horn} with an {@code instrument} string tag.
 *
 * <h2>The goat</h2>
 * The goat is RetroFutureCore's since Core 1.6.0, with or without Caves &amp; Cliffs. 1.19's horn snapping is this
 * mod's: {@link #RULE}, which Core's goat runs each tick. (Until 1.3.0 this class ran it from outside on either
 * family goat, found by name, through reflection.)
 */
public final class GoatHorns {

    private GoatHorns() {
    }

    /** @return the horn this goat drops, or EMPTY when goat horns are switched off */
    public static ItemStack create(boolean screaming, UUID goat) {
        ItemGoatHorn horn = ItemsContent.goatHorn();
        return horn == null ? ItemStack.EMPTY : horn.create(Instrument.forGoat(screaming, goat));
    }

    /**
     * Throws a goat's horn as 1.19's {@code dropHorn}: from the goat's feet, 0.3-0.7 up and up to 0.2 sideways.
     * The goat's own horn state is the caller's.
     *
     * @return the dropped entity, or null with goat horns off
     */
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

    /** 1.19.2's {@code #snaps_goat_horn}: natural logs, stone, packed ice, and iron, coal, copper and emerald ore. */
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

    /**
     * 1.19's horn snapping, handed to RetroFutureCore's goat ({@code retrofuturecore.goat.Goats#setHornSnapping}) from this
     * mod's init while goat horns are on. Core's goat runs 1.19.2's {@code RamTarget} block ending with it: while it
     * charges with its head lowered, touches no mob, and the block ahead of it (or the one above) is in {@code
     * #snaps_goat_horn}, it plays its ram impact, loses a horn (dropped with {@link ItemsContent#HORN_BREAK}) and ends
     * the ram with a full cooldown.
     */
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
