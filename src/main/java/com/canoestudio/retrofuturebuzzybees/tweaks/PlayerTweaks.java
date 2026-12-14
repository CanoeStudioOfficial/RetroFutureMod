package com.canoestudio.retrofuturebuzzybees.tweaks;

import com.canoestudio.retrofuturebuzzybees.RetroFutureBuzzyBees;
import com.canoestudio.retrofuturebuzzybees.ModConfig;

import net.minecraft.block.BlockCake;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.CPacketClientStatus;
import net.minecraft.stats.StatList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import com.google.common.base.Predicate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = RetroFutureBuzzyBees.MOD_ID)
public final class PlayerTweaks {

    public static final String FALL_DAMAGE = "fallDamage";
    public static final String FIRE_DAMAGE = "fireDamage";
    public static final String DROWNING_DAMAGE = "drowningDamage";
    public static final String IMMEDIATE_RESPAWN = "doImmediateRespawn";
    public static final String INSOMNIA = "doInsomnia";

    private static final List<UUID> RESPAWN = new ArrayList<UUID>();

    private PlayerTweaks() {
    }

    // ---- beds ----

    @SubscribeEvent
    public static void sleep(PlayerSleepInBedEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!Tweaks.on() || !ModConfig.tweaks.bedSpawn || player.world.isRemote || player.isPlayerSleeping() || !player.isEntityAlive()
                || !player.world.provider.isSurfaceWorld()) {
            return;
        }
        BlockPos bed = event.getPos();
        IBlockState state = player.world.getBlockState(bed);
        EnumFacing facing = state.getBlock() instanceof BlockHorizontal ? state.getValue(BlockHorizontal.FACING) : null;
        if (!inReach(player, bed) && (facing == null || !inReach(player, bed.offset(facing.getOpposite())))) {
            return;
        }
        setSpawn(player, bed);
    }

    private static boolean inReach(EntityPlayer player, BlockPos pos) {
        double middle = Tweaks.on() ? 0.5D : 0.0D;
        return Math.abs(player.posX - (pos.getX() + middle)) <= 3.0D && Math.abs(player.posY - pos.getY()) <= 2.0D
                && Math.abs(player.posZ - (pos.getZ() + middle)) <= 3.0D;
    }

    // ---- bed reach from the middle of the bed (P10) ----

    public static boolean bedInRange(EntityPlayer player, BlockPos bed, @Nullable EnumFacing facing) {
        return inReach(player, bed) || facing != null && inReach(player, bed.offset(facing.getOpposite()));
    }

    public static <T extends Entity> List<T> monstersNearBed(World world, Class<? extends T> type, AxisAlignedBB box,
            @Nullable Predicate<? super T> filter) {
        AxisAlignedBB around = Tweaks.on() ? box.offset(0.5D, 0.0D, 0.5D) : box;
        return world.getEntitiesWithinAABB(type, around, filter);
    }

    static void setSpawn(EntityPlayer player, BlockPos bed) {
        BlockPos old = player.getBedLocation(player.dimension);
        if (bed.equals(old) && !player.isSpawnForced(player.dimension)) {
            return;
        }
        player.setSpawnPoint(bed, false);
        if (bed.equals(player.getBedLocation(player.dimension))) {
            player.sendMessage(new TextComponentTranslation("block.retrofuturebuzzybees.set_spawn"));
        }
    }

    // ---- items thrown out of the Creative inventory ----

    private static final List<EntityItem> THROWN = new ArrayList<EntityItem>();

    static final int CREATIVE_AGE = 4800;

    @SubscribeEvent
    public static void itemJoined(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote && event.getEntity() instanceof EntityItem && Tweaks.on()
                && age((EntityItem) event.getEntity()) == 0) {
            THROWN.add((EntityItem) event.getEntity());
        }
    }

    @SubscribeEvent
    public static void creativeThrown(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || THROWN.isEmpty()) {
            return;
        }
        for (EntityItem item : THROWN) {
            resetCreativeAge(item);
        }
        THROWN.clear();
    }

    static void resetCreativeAge(EntityItem item) {
        if (age(item) == CREATIVE_AGE) {
            try {
                ReflectionHelper.setPrivateValue(EntityItem.class, item, 0, "age", "field_70292_b");
            } catch (RuntimeException e) {
                RetroFutureBuzzyBees.LOGGER.debug("Could not reset a thrown item's age.", e);
            }
        }
    }

    static int age(EntityItem item) {
        try {
            return ReflectionHelper.<Integer, EntityItem>getPrivateValue(EntityItem.class, item, "age", "field_70292_b");
        } catch (RuntimeException e) {
            return -1;
        }
    }

    // ---- eating in Creative ----

    @SubscribeEvent
    public static void eat(PlayerInteractEvent.RightClickItem event) {
        EntityPlayer player = event.getEntityPlayer();
        ItemStack stack = event.getItemStack();
        if (Tweaks.on() && ModConfig.tweaks.creativeEating && player.capabilities.isCreativeMode
                && stack.getItem() instanceof ItemFood && !player.canEat(false)) {
            player.setActiveHand(event.getHand());
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void cake(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        World world = event.getWorld();
        IBlockState state = world.getBlockState(event.getPos());
        if (!Tweaks.on() || !ModConfig.tweaks.creativeEating || !player.capabilities.isCreativeMode
                || !(state.getBlock() instanceof BlockCake) || player.canEat(false)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (world.isRemote) {
            return;
        }
        // 1.12.2's own slice, without the hunger check it cannot pass in Creative.
        player.addStat(StatList.CAKE_SLICES_EATEN);
        player.getFoodStats().addStats(2, 0.1F);
        int bites = state.getValue(BlockCake.BITES);
        if (bites < 6) {
            world.setBlockState(event.getPos(), state.withProperty(BlockCake.BITES, bites + 1), 3);
        } else {
            world.setBlockToAir(event.getPos());
        }
    }

    // ---- game rules ----

    @SubscribeEvent
    public static void load(WorldEvent.Load event) {
        if (!Tweaks.on() || !ModConfig.tweaks.gameRules || event.getWorld().isRemote) {
            return;
        }
        GameRules rules = event.getWorld().getGameRules();
        for (String rule : new String[] {FALL_DAMAGE, FIRE_DAMAGE, DROWNING_DAMAGE, INSOMNIA}) {
            if (!rules.hasRule(rule)) {
                rules.addGameRule(rule, "true", GameRules.ValueType.BOOLEAN_VALUE);
            }
        }
        if (!rules.hasRule(IMMEDIATE_RESPAWN)) {
            rules.addGameRule(IMMEDIATE_RESPAWN, "false", GameRules.ValueType.BOOLEAN_VALUE);
        }
    }

    static boolean rule(World world, String rule) {
        GameRules rules = world.getGameRules();
        return !rules.hasRule(rule) || rules.getBoolean(rule);
    }

    @SubscribeEvent
    public static void attacked(LivingAttackEvent event) {
        if (!Tweaks.on() || !ModConfig.tweaks.gameRules || !(event.getEntityLiving() instanceof EntityPlayer)) {
            return;
        }
        World world = event.getEntityLiving().world;
        DamageSource source = event.getSource();
        if (source == DamageSource.FALL && !rule(world, FALL_DAMAGE)
                || source.isFireDamage() && !rule(world, FIRE_DAMAGE)
                || source == DamageSource.DROWN && !rule(world, DROWNING_DAMAGE)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void died(LivingDeathEvent event) {
        if (Tweaks.on() && ModConfig.tweaks.gameRules && event.getEntityLiving() instanceof EntityPlayerMP
                && event.getEntityLiving().world.getGameRules().hasRule(IMMEDIATE_RESPAWN)
                && event.getEntityLiving().world.getGameRules().getBoolean(IMMEDIATE_RESPAWN)) {
            synchronized (RESPAWN) {
                RESPAWN.add(event.getEntityLiving().getUniqueID());
            }
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        List<UUID> due;
        synchronized (RESPAWN) {
            if (RESPAWN.isEmpty()) {
                return;
            }
            due = new ArrayList<UUID>(RESPAWN);
            RESPAWN.clear();
        }
        for (UUID id : due) {
            EntityPlayerMP player = FMLCommonHandler.instance().getMinecraftServerInstance().getPlayerList().getPlayerByUUID(id);
            if (player != null && player.getHealth() <= 0.0F && player.connection != null) {
                player.connection.processClientStatus(new CPacketClientStatus(CPacketClientStatus.State.PERFORM_RESPAWN));
            }
        }
    }

    private static final ResourceLocation PHANTOM = new ResourceLocation("retrofutureupdateaquatic", "phantom");

    @SubscribeEvent
    public static void spawn(LivingSpawnEvent.CheckSpawn event) {
        if (Tweaks.on() && ModConfig.tweaks.gameRules && PHANTOM.equals(net.minecraft.entity.EntityList.getKey(event.getEntity()))
                && !rule(event.getWorld(), INSOMNIA)) {
            event.setResult(Event.Result.DENY);
        }
    }
}
