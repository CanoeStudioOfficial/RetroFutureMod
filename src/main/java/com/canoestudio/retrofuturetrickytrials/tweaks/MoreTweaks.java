package com.canoestudio.retrofuturetrickytrials.tweaks;

import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFirework;
import net.minecraft.item.ItemFishFood;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.lang.reflect.Method;

/**
 * The 2026-11-29 audit's smaller changes: wolves eating fish and rabbit stew (1.21.2, with P29), experience orbs
 * bouncing (1.21.4, P30), iron sounds (1.21.5) and rockets boosting on blocks while gliding (1.21.6). The quieter
 * pistons (1.21) are {@code tweaks.client.TweaksClient}'s.
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class MoreTweaks {

    private MoreTweaks() {
    }

    // ------------------------------------------------------------------------------------------
    // Wolf food (1.21.2)
    // ------------------------------------------------------------------------------------------

    /** 1.21.2's {@code #wolf_food}: {@code #meat} (1.12.2's wolf meat), the four fish, cooked cod and salmon, rabbit stew. */
    public static boolean isWolfFood(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item instanceof ItemFood && ((ItemFood) item).isWolfsFavoriteMeat() || isNewWolfFood(stack);
    }

    /** The foods 1.21.2 added to {@code #wolf_food}: every fish (raw and cooked) and rabbit stew. */
    static boolean isNewWolfFood(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof ItemFishFood || stack.getItem() == Items.RABBIT_STEW);
    }

    /**
     * P29, the head of {@code EntityWolf.isBreedingItem}: true for fish and rabbit stew, so wolves breed on them, grow
     * up on them and beg for them (1.12.2's {@code EntityAIBeg} asks the same).
     */
    public static boolean wolfBreedingItem(ItemStack stack) {
        return Tweaks.on(ModConfig.tweaks.wolfFood) && isNewWolfFood(stack);
    }

    /**
     * 1.21.11's {@code Wolf.mobInteract}: a hurt tame wolf eats any wolf food and heals twice its nutrition. Fish and
     * stew otherwise go through 1.12.2's {@code EntityAnimal} breeding and growing, here so the stew leaves its bowl
     * ({@code Mob.usePlayerItem}'s use remainder, 1.21.2).
     */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof EntityWolf) || !Tweaks.on(ModConfig.tweaks.wolfFood)) {
            return;
        }
        EntityWolf wolf = (EntityWolf) event.getTarget();
        EntityPlayer player = event.getEntityPlayer();
        ItemStack stack = event.getItemStack();
        if (!isWolfFood(stack)) {
            return;
        }
        boolean server = !wolf.world.isRemote;
        boolean handled = false;
        if (wolf.isTamed() && wolf.getHealth() < wolf.getMaxHealth()) {
            if (server) {
                int nutrition = ((ItemFood) stack.getItem()).getHealAmount(stack);
                use(player, event.getHand(), stack);
                wolf.heal(2.0F * nutrition);
            }
            handled = true;
        } else if (isNewWolfFood(stack)) {
            if (wolf.getGrowingAge() == 0 && !wolf.isInLove()) {
                if (server) {
                    use(player, event.getHand(), stack);
                    wolf.setInLove(player);
                }
                handled = true;
            } else if (wolf.isChild()) {
                if (server) {
                    use(player, event.getHand(), stack);
                    wolf.ageUp((int) ((float) (-wolf.getGrowingAge() / 20) * 0.1F), true);
                }
                handled = true;
            }
        }
        if (handled) {
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
        }
    }

    /** 1.21.11's {@code Mob.usePlayerItem}: one used (not in creative), and rabbit stew's bowl given back. */
    static void use(EntityPlayer player, EnumHand hand, ItemStack stack) {
        if (player.capabilities.isCreativeMode) {
            return;
        }
        boolean bowl = stack.getItem() == Items.RABBIT_STEW;
        stack.shrink(1);
        if (!bowl) {
            return;
        }
        ItemStack remainder = new ItemStack(Items.BOWL);
        if (stack.isEmpty()) {
            player.setHeldItem(hand, remainder);
        } else if (!player.inventory.addItemStackToInventory(remainder)) {
            player.dropItem(remainder, false);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Experience orbs bounce (1.21.4)
    // ------------------------------------------------------------------------------------------

    /** The vertical motion an orb moved with this tick, between P30's two calls (one orb ticks at a time per thread). */
    private static final ThreadLocal<double[]> ORB_MOTION_Y = ThreadLocal.withInitial(() -> new double[1]);

    /** P30, in place of {@code EntityXPOrb.onUpdate}'s {@code this.move(...)}: the same move, remembering its y. */
    public static void orbMove(EntityXPOrb orb, MoverType type, double x, double y, double z) {
        ORB_MOTION_Y.get()[0] = y;
        orb.move(type, x, y, z);
    }

    /**
     * P30, before {@code EntityXPOrb.onUpdate} returns: 1.21.4's {@code ExperienceOrb.tick}, an orb that lands faster
     * than its gravity bounces back up with 0.4 of its speed. 1.12.2's landing sets the motion to 0.
     */
    public static void orbLanded(EntityXPOrb orb) {
        double y = ORB_MOTION_Y.get()[0];
        double gravity = orb.hasNoGravity() ? 0.0D : 0.029999999329447746D;
        if (orb.collidedVertically && y < -gravity && orb.onGround && Tweaks.on(ModConfig.tweaks.xpOrbsBounce)) {
            orb.motionY = -y * 0.4D;
        }
    }

    // ------------------------------------------------------------------------------------------
    // Iron sounds (1.21.5)
    // ------------------------------------------------------------------------------------------

    /** 1.21.5's {@code SoundType.IRON}: the five {@code block.iron.*} events, volume and pitch 1. */
    private static SoundType iron;

    /** The blocks of {@code SoundType.IRON} in 1.21.5 (and {@code BlockSetType.IRON}'s three). */
    static final String[] IRON_BLOCKS = {"iron_block", "iron_bars", "iron_door", "iron_trapdoor", "heavy_weighted_pressure_plate"};

    /** Pre-init: the sound events, so the sound registry event registers them. */
    public static void preInit() {
        if (ModConfig.tweaks.enabled && ModConfig.tweaks.ironSounds) {
            iron = Content.soundType("iron", 1.0F, 1.0F);
        }
    }

    /** Init: the iron blocks take the iron sounds (the blocks registered under those names now, a replacement too). */
    public static void init() {
        if (iron == null) {
            return;
        }
        Method set;
        try {
            set = Tweaks.method(Block.class, "setSoundType", "func_149672_a", SoundType.class);
        } catch (RuntimeException e) {
            set = null;
        }
        if (set == null) {
            return;
        }
        for (String name : IRON_BLOCKS) {
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("minecraft", name));
            if (block == null) {
                continue;
            }
            try {
                set.invoke(block, iron);
            } catch (ReflectiveOperationException e) {
                RetroFutureTrickyTrials.LOGGER.warn("Iron sounds: could not set {}'s sounds", name, e);
            }
        }
    }

    /** @return the iron sound type, or null while the change is off; for the self-test */
    public static SoundType ironSoundType() {
        return iron;
    }

    // ------------------------------------------------------------------------------------------
    // Rockets while gliding (1.21.6)
    // ------------------------------------------------------------------------------------------

    /**
     * 1.21.6's {@code FireworkRocketItem.useOn} passes while the player glides, so the use goes on to the item's own
     * use, the boost. The block is still used first (a door, a chest), as in 1.21.6; only the placing is skipped.
     */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getItemStack().getItem() instanceof ItemFirework && event.getEntityPlayer().isElytraFlying()
                && Tweaks.on(ModConfig.tweaks.rocketsBoostOnBlocks)) {
            event.setUseItem(Event.Result.DENY);
        }
    }
}
