package com.canoestudio.retrofuturetrailsandtales.sign;

import com.canoestudio.retrofuturecore.gameevent.GameEvent;
import com.canoestudio.retrofuturetrailsandtales.common.Vibrations;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.DyeUtils;

import javax.annotation.Nullable;

public final class SignInteraction {

    enum Kind { DYE, GLOW, UNGLOW, WAX }

    private SignInteraction() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!SignsContent.enabled() || event.getUseBlock() == Event.Result.DENY) {
            return;
        }
        World world = event.getWorld();
        TileEntity tile = world.getTileEntity(event.getPos());
        if (!(tile instanceof TileEntitySign)) {
            return;
        }
        EntityPlayer player = event.getEntityPlayer();
        if (player.isSneaking() && (!player.getHeldItemMainhand().isEmpty() || !player.getHeldItemOffhand().isEmpty())) {
            return;
        }
        event.setCanceled(true);
        if (world.isRemote) {
            // 1.20's client answers CONSUME or SUCCESS here: the server decides. Forge still sends the click.
            event.setCancellationResult(EnumActionResult.SUCCESS);
            return;
        }
        event.setCancellationResult(use((TileEntitySign) tile, player, event.getItemStack()));
    }

    public static EnumActionResult use(TileEntitySign sign, EntityPlayer player, ItemStack held) {
        boolean front = SignSides.isFacingFront(sign, player);
        boolean commands = SignEditing.runCommands(sign, player, front);
        if (SignSides.waxed(sign)) {
            sign.getWorld().playSound(null, sign.getPos(), SignsContent.WAXED_INTERACT_FAIL, SoundCategory.BLOCKS, 1.0F, 1.0F);
            return EnumActionResult.PASS;
        }
        boolean mayBuild = player.capabilities.allowEdit;
        boolean otherEditing = SignEditing.otherPlayerEditing(sign, player);
        Kind kind = kind(held, sign, front);
        if (kind != null && mayBuild && !otherEditing && apply(kind, held, sign, front, player)) {
            net.minecraft.item.Item used = held.getItem();
            if (!player.capabilities.isCreativeMode) {
                held.shrink(1);
            }
            if (StatList.getObjectUseStats(used) != null) {
                player.addStat(StatList.getObjectUseStats(used));
            }
            // 1.20: dye, glow ink, ink and wax all post block_change from the player.
            Vibrations.block(sign.getWorld(), GameEvent.BLOCK_CHANGE, sign.getPos(), player, sign.getWorld().getBlockState(sign.getPos()));
            SignEditing.changed(sign);
            return EnumActionResult.SUCCESS;
        }
        if (commands) {
            return EnumActionResult.SUCCESS;
        }
        if (!otherEditing && mayBuild && SignSides.editableText(sign, front)) {
            if (player instanceof EntityPlayerMP) {
                SignEditing.open((EntityPlayerMP) player, sign, front);
            }
            return EnumActionResult.SUCCESS;
        }
        return EnumActionResult.PASS;
    }

    @Nullable
    static Kind kind(ItemStack held, TileEntitySign sign, boolean front) {
        if (held.isEmpty()) {
            return null;
        }
        if (SignsContent.honeycomb != null && held.getItem() == SignsContent.honeycomb) {
            return Kind.WAX;
        }
        if (SignsContent.glowInkSac != null && held.getItem() == SignsContent.glowInkSac) {
            return Kind.GLOW;
        }
        if (held.getItem() == Items.DYE) {
            int meta = held.getMetadata();
            if (meta == EnumDyeColor.BLACK.getDyeDamage()) {
                // The ink sac.
                return SignsContent.modernDyes || SignSides.glowing(sign, front) ? Kind.UNGLOW : Kind.DYE;
            }
            if (SignsContent.modernDyes && (meta == EnumDyeColor.BROWN.getDyeDamage()
                    || meta == EnumDyeColor.BLUE.getDyeDamage() || meta == EnumDyeColor.WHITE.getDyeDamage())) {
                return null;
            }
            return Kind.DYE;
        }
        return DyeUtils.isDye(held) ? Kind.DYE : null;
    }

    static boolean apply(Kind kind, ItemStack held, TileEntitySign sign, boolean front, EntityPlayer player) {
        World world = sign.getWorld();
        if (kind == Kind.WAX) {
            // HoneycombItem: any sign, text or not. Level event 3003: the wax-on sound (and particles).
            if (!SignSides.setWaxed(sign, true)) {
                return false;
            }
            world.playSound(null, sign.getPos(), SignsContent.HONEYCOMB_WAX_ON, SoundCategory.BLOCKS, 1.0F, 1.0F);
            BlockPos at = sign.getPos();
            com.canoestudio.retrofuturetrailsandtales.network.NetworkHandler.channel.sendToAllAround(new SignNetwork.WaxOn(at),
                    new net.minecraftforge.fml.common.network.NetworkRegistry.TargetPoint(world.provider.getDimension(),
                            at.getX() + 0.5D, at.getY() + 0.5D, at.getZ() + 0.5D, 64.0D));
            return true;
        }
        if (!SignSides.hasMessage(sign, front)) {
            return false;
        }
        switch (kind) {
            case DYE:
                EnumDyeColor color = held.getItem() == Items.DYE ? EnumDyeColor.byDyeDamage(held.getMetadata())
                        : DyeUtils.colorFromStack(held).orElse(null);
                if (color == null || !SignSides.setColor(sign, front, color)) {
                    return false;
                }
                world.playSound(null, sign.getPos(), SignsContent.DYE_USE, SoundCategory.BLOCKS, 1.0F, 1.0F);
                return true;
            case GLOW:
                if (!SignSides.setGlowing(sign, front, true)) {
                    return false;
                }
                world.playSound(null, sign.getPos(), SignsContent.GLOW_INK_SAC_USE, SoundCategory.BLOCKS, 1.0F, 1.0F);
                return true;
            case UNGLOW:
                if (!SignSides.setGlowing(sign, front, false)) {
                    return false;
                }
                world.playSound(null, sign.getPos(), SignsContent.INK_SAC_USE, SoundCategory.BLOCKS, 1.0F, 1.0F);
                return true;
            default:
                return false;
        }
    }
}
