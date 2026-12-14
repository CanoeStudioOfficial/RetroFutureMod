package com.canoestudio.retrofuturebuzzybees.tweaks;

import com.canoestudio.retrofuturebuzzybees.ModConfig;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketEntityEffect;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

import javax.annotation.Nullable;

public final class HiddenEffects {

    private HiddenEffects() {
    }

    public static boolean on() {
        return Tweaks.on() && ModConfig.tweaks.hiddenEffects;
    }

    public static HiddenEffectHolder holder(PotionEffect effect) {
        return (HiddenEffectHolder) (Object) effect;
    }

    @Nullable
    public static PotionEffect hidden(PotionEffect effect) {
        return holder(effect).retrofuturebuzzybees$hidden();
    }

    // -------------------------------------------------------------------------------------- adding one

    public static void combine(PotionEffect existing, PotionEffect added, EntityLivingBase entity) {
        if (!on() || !((Object) existing instanceof HiddenEffectHolder)) {
            existing.combine(added);
            return;
        }
        if (entity.world.isRemote) {
            holder(existing).retrofuturebuzzybees$set(added.getDuration(), added.getAmplifier(), added.getIsAmbient(), added.doesShowParticles());
            return;
        }
        update(existing, added);
    }

    public static boolean update(PotionEffect self, PotionEffect other) {
        HiddenEffectHolder h = holder(self);
        int duration = self.getDuration();
        int amplifier = self.getAmplifier();
        boolean ambient = self.getIsAmbient();
        boolean particles = self.doesShowParticles();
        boolean changed = false;
        if (other.getAmplifier() > amplifier) {
            if (other.getDuration() < duration) {
                // The weaker, longer effect waits under the stronger one.
                PotionEffect below = h.retrofuturebuzzybees$hidden();
                PotionEffect kept = new PotionEffect(self);
                holder(kept).retrofuturebuzzybees$setHidden(below);
                h.retrofuturebuzzybees$setHidden(kept);
            }
            amplifier = other.getAmplifier();
            duration = other.getDuration();
            changed = true;
        } else if (other.getDuration() > duration) {
            if (other.getAmplifier() == amplifier) {
                duration = other.getDuration();
                changed = true;
            } else if (h.retrofuturebuzzybees$hidden() == null) {
                h.retrofuturebuzzybees$setHidden(new PotionEffect(other));
            } else {
                update(h.retrofuturebuzzybees$hidden(), other);
            }
        }
        if (!other.getIsAmbient() && ambient || changed) {
            ambient = other.getIsAmbient();
            changed = true;
        }
        if (other.doesShowParticles() != particles) {
            particles = other.doesShowParticles();
            changed = true;
        }
        h.retrofuturebuzzybees$set(duration, amplifier, ambient, particles);
        return changed;
    }

    // --------------------------------------------------------------------------------------------- ticking

    public static int tick(PotionEffect effect, EntityLivingBase entity) {
        HiddenEffectHolder h = holder(effect);
        if (h.retrofuturebuzzybees$hidden() == null || !on()) {
            return -1;
        }
        if (effect.getDuration() > 0) {
            if (effect.getPotion().isReady(effect.getDuration(), effect.getAmplifier())) {
                effect.performEffect(entity);
            }
            for (PotionEffect e = effect; e != null; e = hidden(e)) {
                holder(e).retrofuturebuzzybees$setDuration(e.getDuration() - 1);
            }
            PotionEffect next = h.retrofuturebuzzybees$hidden();
            if (effect.getDuration() == 0 && next != null) {
                int oldAmplifier = effect.getAmplifier();
                h.retrofuturebuzzybees$set(next.getDuration(), next.getAmplifier(), next.getIsAmbient(), next.doesShowParticles());
                effect.setCurativeItems(next.getCurativeItems());
                h.retrofuturebuzzybees$setHidden(hidden(next));
                changed(entity, effect, oldAmplifier);
            }
        }
        return effect.getDuration() > 0 ? 1 : 0;
    }

    private static void changed(EntityLivingBase entity, PotionEffect effect, int oldAmplifier) {
        if (entity.world.isRemote) {
            return;
        }
        effect.getPotion().removeAttributesModifiersFromEntity(entity, entity.getAttributeMap(), oldAmplifier);
        effect.getPotion().applyAttributesModifiersToEntity(entity, entity.getAttributeMap(), effect.getAmplifier());
        try {
            ObfuscationReflectionHelper.setPrivateValue(EntityLivingBase.class, entity, true, "field_70752_e");
        } catch (RuntimeException ignored) {
            // Only the particle color waits for the next change.
        }
        if (entity instanceof EntityPlayerMP && ((EntityPlayerMP) entity).connection != null) {
            ((EntityPlayerMP) entity).connection.sendPacket(new SPacketEntityEffect(entity.getEntityId(), effect));
        }
    }

    // ----------------------------------------------------------------------------------------------- saving

    public static NBTTagCompound write(PotionEffect effect, NBTTagCompound nbt) {
        PotionEffect hidden = hidden(effect);
        if (hidden != null) {
            nbt.setTag("HiddenEffect", hidden.writeCustomPotionEffectToNBT(new NBTTagCompound()));
        }
        return nbt;
    }

    @Nullable
    public static PotionEffect read(@Nullable PotionEffect effect, NBTTagCompound nbt) {
        if (effect != null && nbt.hasKey("HiddenEffect", 10)) {
            NBTTagCompound tag = nbt.getCompoundTag("HiddenEffect");
            if (!tag.hasKey("Id", 99)) {
                // 1.15.2 itself writes the Id; a hidden effect is always the same kind as the one it is under.
                tag = tag.copy();
                tag.setByte("Id", nbt.getByte("Id"));
            }
            holder(effect).retrofuturebuzzybees$setHidden(PotionEffect.readCustomPotionEffectFromNBT(tag));
        }
        return effect;
    }
}
