package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

public final class Gossip {

    private static final String ROOT = "retrofuturevillageandpillage";
    private static final String GOSSIP = "Gossip";
    private static final String LAST_DECAY = "LastGossipDecay";

    private static final int TAG_COMPOUND = 10;
    private static final int TAG_ANY_NUMBER = 99;

    private static final String LAST_GOSSIP = "LastGossip";

    private static final long GOSSIP_COOLDOWN = 1200L;

    private static final int DRAWS_PER_MEETING = 10;

    private static final long DECAY_INTERVAL = 24000L;

    private Gossip() {
    }

    private static NBTTagCompound root(EntityVillager villager) {
        return VillagerTradeData.root(villager);
    }

    private static NBTTagCompound all(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        if (!tag.hasKey(GOSSIP, TAG_COMPOUND)) {
            tag.setTag(GOSSIP, new NBTTagCompound());
        }
        return tag.getCompoundTag(GOSSIP);
    }

    private static NBTTagCompound about(EntityVillager villager, UUID player) {
        NBTTagCompound gossip = all(villager);
        String key = player.toString();

        if (!gossip.hasKey(key, TAG_COMPOUND)) {
            gossip.setTag(key, new NBTTagCompound());
        }

        return gossip.getCompoundTag(key);
    }

    public static void add(EntityVillager villager, UUID player, GossipType type, int amount) {
        if (!ModConfig.pricing.gossipEnabled || amount <= 0) {
            return;
        }

        NBTTagCompound mine = about(villager, player);
        int updated = Math.min(mine.getInteger(type.id) + amount, type.max);

        mine.setInteger(type.id, updated);
    }

    public static boolean wasCured(EntityVillager villager) {
        NBTTagCompound gossip = root(villager).getCompoundTag(GOSSIP);
        for (String player : gossip.getKeySet()) {
            if (gossip.getCompoundTag(player).getInteger(GossipType.MAJOR_POSITIVE.id) > 0) {
                return true;
            }
        }
        return false;
    }

    public static int reputation(EntityVillager villager, EntityPlayer player) {
        if (!ModConfig.pricing.gossipEnabled) {
            return 0;
        }

        NBTTagCompound mine = about(villager, player.getUniqueID());
        int total = 0;

        for (GossipType type : GossipType.values()) {
            total += mine.getInteger(type.id) * type.weight;
        }

        return total;
    }

    public static int specialPriceFor(int reputation, double multiplier) {
        if (reputation == 0) {
            return 0;
        }

        return -MathHelper.floor((float) reputation * (float) multiplier);
    }

    public static void decayIfDue(EntityVillager villager) {
        if (!ModConfig.pricing.gossipEnabled) {
            return;
        }

        NBTTagCompound tag = root(villager);
        long now = villager.world.getTotalWorldTime();
        long last = tag.hasKey(LAST_DECAY, TAG_ANY_NUMBER) ? tag.getLong(LAST_DECAY) : 0L;

        if (last == 0L) {
            tag.setLong(LAST_DECAY, now);
            return;
        }

        if (now < last + DECAY_INTERVAL) {
            return;
        }

        tag.setLong(LAST_DECAY, now);
        decay(villager);
    }

    private static void decay(EntityVillager villager) {
        NBTTagCompound gossip = all(villager);

        for (String player : gossip.getKeySet().toArray(new String[0])) {
            NBTTagCompound mine = gossip.getCompoundTag(player);

            for (GossipType type : GossipType.values()) {
                int left = mine.getInteger(type.id) - type.decay;

                // 1.14 drops an opinion once what is left of it would be under 2, not at nothing.
                if (left >= 2) {
                    mine.setInteger(type.id, left);
                } else {
                    mine.removeTag(type.id);
                }
            }

            // A player nobody holds any opinion about is not worth a line in the save.
            if (mine.getSize() == 0) {
                gossip.removeTag(player);
            }
        }
    }

    public static void meet(EntityVillager villager, Random random) {
        if (!ModConfig.pricing.gossipEnabled || !ModConfig.pricing.gossipSpreads) {
            return;
        }

        long now = villager.world.getTotalWorldTime();
        if (!readyToTalk(villager, now)) {
            return;
        }

        EntityVillager partner = partnerFor(villager, now, random);
        if (partner == null) {
            return;
        }

        root(villager).setLong(LAST_GOSSIP, now);
        root(partner).setLong(LAST_GOSSIP, now);

        hearFrom(villager, partner, random);

        com.canoestudio.retrofuturevillageandpillage.home.VillageDebug.say(villager, "gossip: exchanged with a neighbour");

        com.canoestudio.retrofuturevillageandpillage.home.GolemSpawner.tryToSpawn(
                villager, com.canoestudio.retrofuturevillageandpillage.home.GolemSpawner.GOSSIP_REQUIREMENT);
    }

    private static void hearFrom(EntityVillager listener, EntityVillager teller, Random random) {
        List<UUID> players = new ArrayList<UUID>();
        List<GossipType> types = new ArrayList<GossipType>();
        List<Integer> values = new ArrayList<Integer>();

        NBTTagCompound told = all(teller);
        for (String player : told.getKeySet()) {
            UUID id = uuidOf(player);
            if (id == null) {
                continue;
            }

            NBTTagCompound held = told.getCompoundTag(player);
            for (GossipType type : GossipType.values()) {
                int value = held.getInteger(type.id);
                if (value != 0) {
                    players.add(id);
                    types.add(type);
                    values.add(Integer.valueOf(value));
                }
            }
        }

        if (players.isEmpty()) {
            return;
        }

        int[] upTo = new int[players.size()];
        int total = 0;
        for (int k = 0; k < players.size(); k++) {
            total += Math.abs(values.get(k).intValue() * types.get(k).weight);
            upTo[k] = total - 1;
        }

        Set<Integer> drawn = new HashSet<Integer>();
        for (int draw = 0; draw < DRAWS_PER_MEETING; draw++) {
            int pick = Arrays.binarySearch(upTo, random.nextInt(total));
            drawn.add(Integer.valueOf(pick < 0 ? -pick - 1 : pick));
        }

        for (Integer k : drawn) {
            GossipType type = types.get(k.intValue());
            int worth = values.get(k.intValue()).intValue() - type.shareFloor;

            if (worth >= 2) {
                hear(listener, players.get(k.intValue()), type, worth);
            }
        }
    }

    private static boolean readyToTalk(EntityVillager villager, long now) {
        NBTTagCompound tag = root(villager);
        if (!tag.hasKey(LAST_GOSSIP, TAG_ANY_NUMBER)) {
            return true;
        }

        long last = tag.getLong(LAST_GOSSIP);

        // Earlier than now as well, for a world whose time was set back.
        return now < last || now >= last + GOSSIP_COOLDOWN;
    }

    @Nullable
    private static EntityVillager partnerFor(EntityVillager villager, long now, Random random) {
        double range = ModConfig.pricing.gossipRange;
        AxisAlignedBB box = villager.getEntityBoundingBox().grow(range);

        List<EntityVillager> willing = new ArrayList<EntityVillager>();
        for (EntityVillager other : villager.world.getEntitiesWithinAABB(EntityVillager.class, box)) {
            if (other != villager && !other.isChild()
                    && other.getDistanceSq(villager) <= range * range
                    && readyToTalk(other, now)
                    && villager.canEntityBeSeen(other)) {
                willing.add(other);
            }
        }

        return willing.isEmpty() ? null : willing.get(random.nextInt(willing.size()));
    }

    public static boolean forgive(EntityVillager villager, UUID player) {
        NBTTagCompound tag = root(villager);
        if (!tag.hasKey(GOSSIP, TAG_COMPOUND)) {
            return false;
        }

        NBTTagCompound gossip = tag.getCompoundTag(GOSSIP);
        String key = player.toString();
        if (!gossip.hasKey(key, TAG_COMPOUND)) {
            return false;
        }

        NBTTagCompound mine = gossip.getCompoundTag(key);
        boolean held = false;

        for (GossipType type : GossipType.values()) {
            if (type.weight < 0 && mine.hasKey(type.id)) {
                mine.removeTag(type.id);
                held = true;
            }
        }

        if (mine.getSize() == 0) {
            gossip.removeTag(key);
        }

        return held;
    }

    private static void hear(EntityVillager villager, UUID player, GossipType type, int amount) {
        NBTTagCompound mine = about(villager, player);

        if (amount > mine.getInteger(type.id)) {
            mine.setInteger(type.id, Math.min(amount, type.max));
        }
    }

    private static UUID uuidOf(String text) {
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            // Not ours to interpret - leave whatever wrote it alone rather than throwing per tick.
            return null;
        }
    }

    public static boolean isEmpty(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        if (!tag.hasKey(GOSSIP, TAG_COMPOUND)) {
            return true;
        }

        Set<String> players = tag.getCompoundTag(GOSSIP).getKeySet();
        return players.isEmpty();
    }
}
