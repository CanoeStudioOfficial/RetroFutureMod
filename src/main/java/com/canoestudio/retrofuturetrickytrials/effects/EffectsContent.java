package com.canoestudio.retrofuturetrickytrials.effects;

import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.common.Owners;

import net.minecraft.init.Blocks;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionHelper;
import net.minecraft.potion.PotionType;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class EffectsContent {

    public static final int DURATION = 3600;

    static final String COBWEB_PLACE = "block.cobweb.place";
    static final String BURST_SOUND = "entity.breeze.wind_burst";

    public static EffectPotion windCharged;
    public static EffectPotion weaving;
    public static EffectPotion oozing;
    public static EffectPotion infested;

    public static PotionType windChargedPotion;
    public static PotionType weavingPotion;
    public static PotionType oozingPotion;
    public static PotionType infestedPotion;

    private EffectsContent() {
    }

    public static boolean enabled() {
        return ModConfig.effects.enabled;
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<Item> event) {
        // Sounds are made before the sound registry event (items come first) so Content registers them.
        if (enabled()) {
            Content.sound(COBWEB_PLACE);
            Content.sound(BURST_SOUND);
        }
    }

    @SubscribeEvent
    public static void registerEffects(RegistryEvent.Register<Potion> event) {
        if (!enabled()) {
            return;
        }
        // 1.21's MobEffects colors.
        windCharged = effect(event, "wind_charged", 12438015);
        weaving = effect(event, "weaving", 7891290);
        oozing = effect(event, "oozing", 10092451);
        infested = effect(event, "infested", 9214860);
    }

    private static EffectPotion effect(RegistryEvent.Register<Potion> event, String name, int color) {
        EffectPotion potion = new EffectPotion(name, color);
        potion.setRegistryName(com.canoestudio.retrofuturetrickytrials.common.VanillaIds.id(name));
        event.getRegistry().register(potion);
        return potion;
    }

    @SubscribeEvent
    public static void registerPotions(RegistryEvent.Register<PotionType> event) {
        if (!enabled()) {
            return;
        }
        windChargedPotion = potion(event, "wind_charged", windCharged);
        weavingPotion = potion(event, "weaving", weaving);
        oozingPotion = potion(event, "oozing", oozing);
        infestedPotion = potion(event, "infested", infested);
    }

    private static PotionType potion(RegistryEvent.Register<PotionType> event, String name, Potion effect) {
        // The base name gives potion.effect.<mod>.<name>, splash_potion.effect..., lingering_potion.effect...
        // and tipped_arrow.effect... for the four item names.
        PotionType type = new PotionType(RetroFutureTrickyTrials.MOD_ID + "." + name, new PotionEffect(effect, DURATION));
        type.setRegistryName(com.canoestudio.retrofuturetrickytrials.common.VanillaIds.id(name));
        event.getRegistry().register(type);
        return type;
    }

    public static void init() {
        if (!enabled()) {
            return;
        }
        Item rod = Owners.ours("breeze_rod");
        if (rod != null) {
            startMix(Ingredient.fromItem(rod), windChargedPotion);
        }
        startMix(Ingredient.fromItem(Item.getItemFromBlock(Blocks.SLIME_BLOCK)), oozingPotion);
        // Plain stone only: 1.12.2's stone item also carries granite, diorite and andesite.
        startMix(Ingredient.fromStacks(new ItemStack(Blocks.STONE, 1, 0)), infestedPotion);
        startMix(Ingredient.fromItem(Item.getItemFromBlock(Blocks.WEB)), weavingPotion);
    }

    private static void startMix(Ingredient ingredient, PotionType potion) {
        PotionHelper.addMix(PotionTypes.WATER, ingredient, PotionTypes.MUNDANE);
        PotionHelper.addMix(PotionTypes.AWKWARD, ingredient, potion);
    }

    static SoundEvent sound(String name) {
        return Content.sound(name);
    }
}
