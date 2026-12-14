package com.canoestudio.retrofuturevillageandpillage.trader;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.monster.EntityEvoker;
import net.minecraft.entity.monster.EntityIllusionIllager;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntityVindicator;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class TraderContent {

    private static final int TRADER_ID = 105;
    private static final int LLAMA_ID = 106;

    private static final int TRADER_EGG_BASE = 0x456296;
    private static final int TRADER_EGG_SPOTS = 0xEAA430;

    public static SoundEvent ambient;
    public static SoundEvent death;
    public static SoundEvent hurt;
    public static SoundEvent no;
    public static SoundEvent yes;
    public static SoundEvent trade;
    public static SoundEvent drinkMilk;
    public static SoundEvent drinkPotion;
    public static SoundEvent disappeared;
    public static SoundEvent reappeared;

    private TraderContent() {
    }

    public static boolean enabled() {
        return ModConfig.trader.enabled;
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!enabled()) {
            RetroFutureVillageAndPillage.LOGGER.info("The wandering trader is off (trader.enabled); not registering it.");
            return;
        }
        event.getRegistry().registerAll(
                EntityEntryBuilder.create().entity(EntityWanderingTrader.class)
                        .id(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "wandering_trader"), TRADER_ID)
                        .name(RetroFutureVillageAndPillage.MOD_ID + ".wandering_trader")
                        .egg(TRADER_EGG_BASE, TRADER_EGG_SPOTS).tracker(80, 3, true).build(),
                // The trader llama's egg is the trader's with the colors swapped, as in 1.14.
                EntityEntryBuilder.create().entity(EntityTraderLlama.class)
                        .id(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "trader_llama"), LLAMA_ID)
                        .name(RetroFutureVillageAndPillage.MOD_ID + ".trader_llama")
                        .egg(TRADER_EGG_SPOTS, TRADER_EGG_BASE).tracker(80, 3, true).build());
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (!enabled()) {
            return;
        }
        ambient = sound(event, "ambient");
        death = sound(event, "death");
        hurt = sound(event, "hurt");
        no = sound(event, "no");
        yes = sound(event, "yes");
        trade = sound(event, "trade");
        drinkMilk = sound(event, "drink_milk");
        drinkPotion = sound(event, "drink_potion");
        disappeared = sound(event, "disappeared");
        reappeared = sound(event, "reappeared");
    }

    private static SoundEvent sound(RegistryEvent.Register<SoundEvent> event, String name) {
        // The registry name and the sounds.json key have to match; that is what ties the event to the
        // files listed there.
        ResourceLocation id = new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "entity.wandering_trader." + name);
        SoundEvent sound = new SoundEvent(id).setRegistryName(id);
        event.getRegistry().register(sound);
        return sound;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        if (!enabled() || event.getWorld().isRemote || !(event.getEntity() instanceof EntityCreature)) {
            return;
        }
        EntityCreature mob = (EntityCreature) event.getEntity();

        int priority;
        boolean checkSight;
        if (mob instanceof EntityZombie && !(mob instanceof EntityPigZombie)) {
            priority = 3;
            checkSight = false;
        } else if (mob instanceof com.canoestudio.retrofuturevillageandpillage.illager.EntityPillager) {
            priority = 3;
            checkSight = false;
        } else if (mob instanceof com.canoestudio.retrofuturevillageandpillage.illager.EntityRavager) {
            priority = 4;
            checkSight = true;
        } else if (mob instanceof EntityVindicator) {
            priority = 3;
            checkSight = true;
        } else if (mob instanceof EntityEvoker || mob instanceof EntityIllusionIllager) {
            priority = 3;
            checkSight = false;
        } else {
            return;
        }

        for (EntityAITasks.EntityAITaskEntry entry : mob.targetTasks.taskEntries) {
            if (entry.action instanceof HuntTrader) {
                return;
            }
        }
        mob.targetTasks.addTask(priority, new HuntTrader(mob, checkSight));
        // 1.14's TargetingConditions: an invisible trader is noticed only close up, as an invisible villager is.
        com.canoestudio.retrofuturevillageandpillage.mechanics.Targeting.restrict(mob, EntityWanderingTrader.class,
                com.canoestudio.retrofuturevillageandpillage.mechanics.Targeting::noticed);
    }

    public static final class HuntTrader extends EntityAINearestAttackableTarget<EntityWanderingTrader> {
        HuntTrader(EntityCreature mob, boolean checkSight) {
            super(mob, EntityWanderingTrader.class, checkSight);
        }
    }
}
