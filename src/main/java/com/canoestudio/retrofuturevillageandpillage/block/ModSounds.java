package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class ModSounds {

    public static SoundEvent bellUse;

    public static SoundEvent bellResonate;

    public static SoundEvent raidHorn;

    public static SoundEvent badOmen;
    public static SoundEvent raidOmen;

    public static SoundEvent pillagerAmbient;
    public static SoundEvent pillagerHurt;
    public static SoundEvent pillagerDeath;
    public static SoundEvent pillagerCelebrate;
    public static SoundEvent ravagerAmbient;
    public static SoundEvent ravagerHurt;
    public static SoundEvent ravagerDeath;
    public static SoundEvent ravagerStep;
    public static SoundEvent ravagerAttack;
    public static SoundEvent ravagerRoar;
    public static SoundEvent ravagerStunned;
    public static SoundEvent ravagerCelebrate;
    public static SoundEvent crossbowShoot;
    public static SoundEvent composterFill;
    public static SoundEvent composterFillSuccess;
    public static SoundEvent composterEmpty;
    public static SoundEvent composterReady;
    public static SoundEvent barrelOpen;
    public static SoundEvent barrelClose;
    public static SoundEvent lanternBreak;
    public static SoundEvent lanternStep;
    public static SoundEvent lanternPlace;
    public static SoundEvent lanternHit;
    public static SoundEvent lanternFall;

    public static final net.minecraft.block.SoundType LANTERN = new net.minecraft.block.SoundType(1.0F, 1.0F,
            net.minecraft.init.SoundEvents.BLOCK_METAL_BREAK, net.minecraft.init.SoundEvents.BLOCK_METAL_STEP, net.minecraft.init.SoundEvents.BLOCK_METAL_PLACE,
            net.minecraft.init.SoundEvents.BLOCK_METAL_HIT, net.minecraft.init.SoundEvents.BLOCK_METAL_FALL) {
        @Override
        public SoundEvent getBreakSound() {
            return lanternBreak != null ? lanternBreak : super.getBreakSound();
        }

        @Override
        public SoundEvent getStepSound() {
            return lanternStep != null ? lanternStep : super.getStepSound();
        }

        @Override
        public SoundEvent getPlaceSound() {
            return lanternPlace != null ? lanternPlace : super.getPlaceSound();
        }

        @Override
        public SoundEvent getHitSound() {
            return lanternHit != null ? lanternHit : super.getHitSound();
        }

        @Override
        public SoundEvent getFallSound() {
            return lanternFall != null ? lanternFall : super.getFallSound();
        }
    };

    public static SoundEvent blastFurnaceCrackle;
    public static SoundEvent smokerSmoke;
    public static SoundEvent crossbowLoadingStart;
    public static SoundEvent crossbowLoadingMiddle;
    public static SoundEvent crossbowLoadingEnd;
    public static SoundEvent[] crossbowQuickCharge = new SoundEvent[3];
    public static SoundEvent ominousBottleDispose;

    public static SoundEvent grindstoneUse;

    public static SoundEvent cartographyTableUse;

    public static SoundEvent stonecutterUse;

    public static SoundEvent loomSelectPattern;

    public static SoundEvent loomTakeResult;

    public static SoundEvent bookPut;

    public static SoundEvent bookPageTurn;

    public static SoundEvent smithingTableUse;

    public static SoundEvent cropPlant;

    public static SoundEvent cropBreak;

    public static SoundEvent netherWartPlant;

    public static SoundEvent netherWartBreak;

    public static SoundEvent evokerCelebrate;
    public static SoundEvent vindicatorCelebrate;
    public static SoundEvent witchCelebrate;

    private ModSounds() {
    }

    public static final java.util.Map<String, SoundEvent> WORK = new java.util.HashMap<String, SoundEvent>();

    private static final String[] WORKERS = {"armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman",
            "fletcher", "leatherworker", "librarian", "mason", "shepherd", "toolsmith", "weaponsmith"};

    @SubscribeEvent
    public static void register(RegistryEvent.Register<SoundEvent> event) {
        bellUse = create(event, "block.bell.use");
        bellResonate = create(event, "block.bell.resonate");
        raidHorn = create(event, "event.raid.horn");
        badOmen = create(event, "event.mob_effect.bad_omen");
        raidOmen = create(event, "event.mob_effect.raid_omen");
        pillagerAmbient = create(event, "entity.pillager.ambient");
        pillagerHurt = create(event, "entity.pillager.hurt");
        pillagerDeath = create(event, "entity.pillager.death");
        pillagerCelebrate = create(event, "entity.pillager.celebrate");
        ravagerAmbient = create(event, "entity.ravager.ambient");
        ravagerHurt = create(event, "entity.ravager.hurt");
        ravagerDeath = create(event, "entity.ravager.death");
        ravagerStep = create(event, "entity.ravager.step");
        ravagerAttack = create(event, "entity.ravager.attack");
        ravagerRoar = create(event, "entity.ravager.roar");
        ravagerStunned = create(event, "entity.ravager.stunned");
        ravagerCelebrate = create(event, "entity.ravager.celebrate");
        evokerCelebrate = create(event, "entity.evoker.celebrate");
        vindicatorCelebrate = create(event, "entity.vindicator.celebrate");
        witchCelebrate = create(event, "entity.witch.celebrate");
        crossbowShoot = create(event, "item.crossbow.shoot");
        barrelOpen = create(event, "block.barrel.open");
        barrelClose = create(event, "block.barrel.close");
        lanternBreak = create(event, "block.lantern.break");
        lanternStep = create(event, "block.lantern.step");
        lanternPlace = create(event, "block.lantern.place");
        lanternHit = create(event, "block.lantern.hit");
        lanternFall = create(event, "block.lantern.fall");
        composterFill = create(event, "block.composter.fill");
        composterFillSuccess = create(event, "block.composter.fill_success");
        composterEmpty = create(event, "block.composter.empty");
        composterReady = create(event, "block.composter.ready");
        blastFurnaceCrackle = create(event, "block.blastfurnace.fire_crackle");
        smokerSmoke = create(event, "block.smoker.smoke");
        crossbowLoadingStart = create(event, "item.crossbow.loading_start");
        crossbowLoadingMiddle = create(event, "item.crossbow.loading_middle");
        crossbowLoadingEnd = create(event, "item.crossbow.loading_end");
        for (int level = 1; level <= 3; level++) {
            crossbowQuickCharge[level - 1] = create(event, "item.crossbow.quick_charge_" + level);
        }
        // Nothing plays it since the ominous bottle became Tricky Trials' (2.7.4); kept registered for saved worlds.
        ominousBottleDispose = create(event, "item.ominous_bottle.dispose");
        grindstoneUse = create(event, "block.grindstone.use");
        cartographyTableUse = create(event, "ui.cartography_table.take_result");
        stonecutterUse = create(event, "ui.stonecutter.take_result");
        loomSelectPattern = create(event, "ui.loom.select_pattern");
        loomTakeResult = create(event, "ui.loom.take_result");
        bookPut = create(event, "item.book.put");
        bookPageTurn = create(event, "item.book.page_turn");
        smithingTableUse = create(event, "block.smithing_table.use");
        cropPlant = create(event, "item.crop.plant");
        cropBreak = create(event, "block.crop.break");
        netherWartPlant = create(event, "item.nether_wart.plant");
        netherWartBreak = create(event, "block.nether_wart.break");
        for (String profession : WORKERS) {
            WORK.put(profession, create(event, "entity.villager.work_" + profession));
        }
    }

    private static SoundEvent create(RegistryEvent.Register<SoundEvent> event, String name) {
        ResourceLocation id = new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, name);

        // The registry name and the sounds.json key have to match, which is what ties the event to
        // the files listed there.
        SoundEvent sound = new SoundEvent(id).setRegistryName(id);
        event.getRegistry().register(sound);
        return sound;
    }
}
