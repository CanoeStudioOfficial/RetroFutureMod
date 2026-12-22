package com.canoestudio.retrofutureupdateaquatic.mechanics;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.BlockBed;
import net.minecraft.enchantment.EnchantmentProtection;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.List;

/**
 * A bed that explodes where beds don't work (the Nether, the End) kills with its own death message (1.13, 17w48a;
 * 1.14.4's {@code DamageSource.netherBedExplosion}, today's {@code badRespawnPoint}): "Steve was killed by
 * [Intentional Game Design]", the link going to the bug report MCPE-28723.
 *
 * <p>1.12.2's bed blows up through a plain {@code newExplosion} with no source. The bed used is noted when the player
 * clicks it; when that explosion goes off (Forge's detonate event, the same tick), this deals its damage and knockback
 * itself, exactly as 1.12.2's {@code Explosion.doExplosionA} would, but with the bed's damage source, and takes the
 * entities off vanilla's list.
 */
@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class BedExplosion {

    private static World pendingWorld;
    private static BlockPos pendingPos;
    private static long pendingTime;

    private BedExplosion() {
    }

    /** Today's {@code badRespawnPoint}: an explosion, scaled by difficulty, with the link in its message. */
    public static DamageSource source() {
        return new DamageSource("badRespawnPoint") {
            @Override
            public ITextComponent getDeathMessage(EntityLivingBase killed) {
                ITextComponent link = new TextComponentString("[").appendSibling(new TextComponentTranslation("death.attack.badRespawnPoint.link"))
                        .appendText("]");
                link.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, "https://bugs.mojang.com/browse/MCPE-28723"))
                        .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentString("MCPE-28723")));
                return new TextComponentTranslation("death.attack.badRespawnPoint.message", killed.getDisplayName(), link);
            }
        }.setDifficultyScaled().setExplosion();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void useBed(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        if (world.isRemote || event.isCanceled() || !ModConfig.mechanics.bedDeathMessage
                || !(world.getBlockState(event.getPos()).getBlock() instanceof BlockBed)
                || world.provider.canSleepAt(event.getEntityPlayer(), event.getPos()) != WorldProvider.WorldSleepResult.BED_EXPLODES) {
            return;
        }
        mark(world, event.getPos());
    }

    /** The next explosion at this bed, this tick, is the bed's. */
    public static void mark(World world, BlockPos pos) {
        pendingWorld = world;
        pendingPos = pos;
        pendingTime = world.getTotalWorldTime();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void detonate(ExplosionEvent.Detonate event) {
        World world = event.getWorld();
        if (pendingWorld != world || pendingPos == null || world.getTotalWorldTime() != pendingTime
                || event.getExplosion().getExplosivePlacedBy() != null) {
            return;
        }
        Vec3d at = event.getExplosion().getPosition();
        if (at.squareDistanceTo(pendingPos.getX() + 0.5, pendingPos.getY() + 0.5, pendingPos.getZ() + 0.5) > 1.6 * 1.6) {
            return;
        }
        pendingWorld = null;
        pendingPos = null;
        damage(world, at, 5.0F, event.getAffectedEntities(), event.getExplosion().getPlayerKnockbackMap());
        event.getAffectedEntities().clear();
    }

    @SubscribeEvent
    public static void unload(net.minecraftforge.event.world.WorldEvent.Unload event) {
        if (pendingWorld == event.getWorld()) {
            pendingWorld = null;
            pendingPos = null;
        }
    }

    /** 1.12.2's {@code Explosion.doExplosionA} entity loop, with the bed's damage source. */
    static void damage(World world, Vec3d at, float size, List<Entity> entities, java.util.Map<EntityPlayer, Vec3d> knockback) {
        float f3 = size * 2.0F;
        DamageSource source = source();
        for (Entity entity : entities) {
            if (entity.isImmuneToExplosions()) {
                continue;
            }
            double d12 = entity.getDistance(at.x, at.y, at.z) / f3;
            if (d12 > 1.0D) {
                continue;
            }
            double d5 = entity.posX - at.x;
            double d7 = entity.posY + entity.getEyeHeight() - at.y;
            double d9 = entity.posZ - at.z;
            double d13 = MathHelper.sqrt(d5 * d5 + d7 * d7 + d9 * d9);
            if (d13 == 0.0D) {
                continue;
            }
            d5 /= d13;
            d7 /= d13;
            d9 /= d13;
            double d14 = world.getBlockDensity(at, entity.getEntityBoundingBox());
            double d10 = (1.0D - d12) * d14;
            entity.attackEntityFrom(source, (float) ((int) ((d10 * d10 + d10) / 2.0D * 7.0D * f3 + 1.0D)));
            double d11 = entity instanceof EntityLivingBase ? EnchantmentProtection.getBlastDamageReduction((EntityLivingBase) entity, d10) : d10;
            entity.motionX += d5 * d11;
            entity.motionY += d7 * d11;
            entity.motionZ += d9 * d11;
            if (entity instanceof EntityPlayer) {
                EntityPlayer player = (EntityPlayer) entity;
                if (!player.isSpectator() && (!player.isCreative() || !player.capabilities.isFlying)) {
                    knockback.put(player, new Vec3d(d5 * d10, d7 * d10, d9 * d10));
                }
            }
        }
    }
}
