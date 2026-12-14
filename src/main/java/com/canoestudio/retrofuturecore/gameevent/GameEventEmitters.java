package com.canoestudio.retrofuturecore.gameevent;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.entity.EntityAreaEffectCloud;
import net.minecraft.entity.EntityLeashKnot;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityEnderEye;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityEvoker;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityVex;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityRabbit;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityEvokerFangs;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityParrot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemArmorStand;
import net.minecraft.item.ItemBoat;
import net.minecraft.item.ItemElytra;
import net.minecraft.item.ItemEndCrystal;
import net.minecraft.item.ItemHangingEntity;
import net.minecraft.item.ItemMinecart;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemShield;
import net.minecraft.item.ItemSkull;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.IShearable;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.world.NoteBlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class GameEventEmitters {

    private static final Map<Entity, int[]> WALKED = new WeakHashMap<Entity, int[]>();

    private static final List<Click> CLICKS = new ArrayList<Click>();

    private static final Map<EntityPlayer, BlockPos> LAST_CLICK = new WeakHashMap<EntityPlayer, BlockPos>();

    private static final Set<BlockPos> PISTONS = new HashSet<BlockPos>();

    private static final Set<Entity> SWELLING = Collections.newSetFromMap(new WeakHashMap<Entity, Boolean>());

    private static final Set<Entity> SHAKING = Collections.newSetFromMap(new WeakHashMap<Entity, Boolean>());

    private static java.lang.reflect.Field wolfShaking;

    private static final Set<Entity> BOLTS = Collections.newSetFromMap(new WeakHashMap<Entity, Boolean>());

    private static final Map<World, Set<BlockPos>> HANDLED = new WeakHashMap<World, Set<BlockPos>>();

    private static final List<Entity> JOINED = new ArrayList<Entity>();

    private static final List<Hit> HITS = new ArrayList<Hit>();

    private static final Set<Entity> FROM_SPAWNERS = Collections.newSetFromMap(new WeakHashMap<Entity, Boolean>());

    private static final Set<Entity> DRINKING = Collections.newSetFromMap(new WeakHashMap<Entity, Boolean>());

    private static final Map<Entity, int[]> CARROTS = new WeakHashMap<Entity, int[]>();

    private static final Map<Entity, Vec3d> CHORUS = new WeakHashMap<Entity, Vec3d>();

    private static final Map<EntityPlayerMP, Integer> TOTEMS = new WeakHashMap<EntityPlayerMP, Integer>();

    private static final List<Object[]> DOUSED = new ArrayList<Object[]>();

    private static java.lang.reflect.Field sheepTimer;
    private static java.lang.reflect.Field carrotTicks;

    private static final List<Predicate<ItemStack>> ENTITY_PLACERS = new CopyOnWriteArrayList<Predicate<ItemStack>>();

    private GameEventEmitters() {
    }

    public static void addEntityPlacer(Predicate<ItemStack> items) {
        ENTITY_PLACERS.add(items);
    }

    private static final class Click {
        final World world;
        final EntityPlayer player;
        final BlockPos pos;
        final IBlockState before;
        final ItemStack held;
        final ItemStack heldCopy;
        final int heldCount;

        Click(World world, EntityPlayer player, BlockPos pos, IBlockState before, ItemStack held) {
            this.world = world;
            this.player = player;
            this.pos = pos;
            this.before = before;
            this.held = held;
            this.heldCopy = held.copy();
            this.heldCount = held.getCount();
        }

        boolean used() {
            return this.held.getCount() < this.heldCount;
        }
    }

    private static final class Hit {
        final Entity target;
        final Entity attacker;
        final boolean framed;

        Hit(Entity target, Entity attacker) {
            this.target = target;
            this.attacker = attacker;
            this.framed = target instanceof EntityItemFrame && !((EntityItemFrame) target).getDisplayedItem().isEmpty();
        }
    }

    private static void emit(World world, GameEvent event, Vec3d pos, Entity source, IBlockState state) {
        GameEvents.emit(world, event, pos, GameEventContext.of(source, state));
    }

    private static Vec3d at(Entity e) {
        return new Vec3d(e.posX, e.posY, e.posZ);
    }

    // --- movement ----------------------------------------------------------------------------

    @SubscribeEvent
    public static void livingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        World world = e.world;
        if (world.isRemote || !GameEvents.active()) {
            return;
        }
        int walked = (int) e.distanceWalkedOnStepModified;
        boolean inWater = e.isInWater();
        int[] last = WALKED.get(e);
        if (last == null) {
            last = new int[] {walked, inWater ? 1 : 0};
            WALKED.put(e, last);
        }
        if (inWater && last[1] == 0 && e.ticksExisted > 1) {
            emit(world, GameEvent.SPLASH, at(e), e, null);
        }
        last[1] = inWater ? 1 : 0;
        if (walked > last[0]) {
            last[0] = walked;
            if (!e.isRiding()) {
                if (e instanceof EntityFlying || e instanceof EntityBat || (e instanceof EntityParrot && !e.onGround)) {
                    emit(world, GameEvent.FLAP, at(e), e, null);
                } else if (inWater) {
                    emit(world, GameEvent.SWIM, at(e), e, null);
                } else if (e.onGround) {
                    BlockPos below = new BlockPos(e.posX, e.posY - 0.2D, e.posZ);
                    IBlockState ground = world.getBlockState(below);
                    if (ground.getMaterial() != Material.AIR) {
                        emit(world, GameEvent.STEP, at(e), e, ground);
                    }
                }
            }
        } else if (walked < last[0]) {
            last[0] = walked;
        }
        if (e.isElytraFlying() && ticksElytraFlying(e) % 10 == 0) {
            emit(world, GameEvent.ELYTRA_GLIDE, at(e), e, null);
        }
        if (e instanceof net.minecraft.entity.passive.EntityWolf && GameEvents.isAtLeast("1.20")) {
            boolean shaking = wolfShaking(e);
            if (shaking && SHAKING.add(e)) {
                // 1.20's Wolf.tick: entity_action as the shake starts (shakeAnim 0).
                emit(world, GameEvent.ENTITY_ACTION, at(e), e, null);
            } else if (!shaking) {
                SHAKING.remove(e);
            }
        }
        if (e instanceof EntityCreeper) {
            boolean swelling = ((EntityCreeper) e).getCreeperState() > 0;
            if (swelling && SWELLING.add(e)) {
                emit(world, GameEvent.PRIME_FUSE, at(e), e, null);
            } else if (!swelling) {
                SWELLING.remove(e);
            }
        }
        if (e instanceof EntityChicken) {
            chicken((EntityChicken) e);
        }
        if (GameEvents.isAtLeast("1.20")) {
            if (e instanceof EntityWitch) {
                witch((EntityWitch) e);
            } else if (e instanceof EntitySheep) {
                sheep((EntitySheep) e);
            } else if (e instanceof EntityRabbit) {
                rabbit((EntityRabbit) e);
            }
        }
    }

    private static void chicken(EntityChicken c) {
        if (!c.isChild() && !c.isChickenJockey() && c.timeUntilNextEgg <= 1) {
            emit(c.world, GameEvent.ENTITY_PLACE, at(c), c, null);
        }
    }

    private static void witch(EntityWitch w) {
        if (w.isDrinkingPotion()) {
            DRINKING.add(w);
        } else if (DRINKING.remove(w)) {
            emit(w.world, GameEvent.DRINK, at(w), w, null);
        }
    }

    private static void sheep(EntitySheep sheep) {
        try {
            if (sheepTimer == null) {
                sheepTimer = net.minecraftforge.fml.common.ObfuscationReflectionHelper.findField(EntitySheep.class, "field_70899_e");
            }
            if (sheepTimer.getInt(sheep) == 4) {
                emit(sheep.world, GameEvent.EAT, at(sheep), sheep, null);
            }
        } catch (RuntimeException | IllegalAccessException ex) {
            // left silent
        }
    }

    private static void rabbit(EntityRabbit rabbit) {
        int ticks;
        try {
            if (carrotTicks == null) {
                carrotTicks = net.minecraftforge.fml.common.ObfuscationReflectionHelper.findField(EntityRabbit.class, "field_175541_bs");
            }
            ticks = carrotTicks.getInt(rabbit);
        } catch (RuntimeException | IllegalAccessException ex) {
            return;
        }
        int[] last = CARROTS.get(rabbit);
        if (last == null) {
            CARROTS.put(rabbit, new int[] {ticks});
            return;
        }
        boolean ate = last[0] == 0 && ticks > 0;
        last[0] = ticks;
        if (!ate) {
            return;
        }
        BlockPos feet = new BlockPos(rabbit);
        for (BlockPos p : BlockPos.getAllInBox(feet.add(-1, -1, -1), feet.add(1, 1, 1))) {
            IBlockState state = rabbit.world.getBlockState(p);
            if (state.getBlock() instanceof net.minecraft.block.BlockCarrot && rabbit.getDistanceSqToCenter(p) <= 1.0D) {
                GameEvents.emit(rabbit.world, GameEvent.BLOCK_CHANGE, p.toImmutable(), GameEventContext.of(rabbit, state));
                return;
            }
        }
    }

    private static boolean wolfShaking(Entity wolf) {
        try {
            if (wolfShaking == null) {
                wolfShaking = net.minecraftforge.fml.common.ObfuscationReflectionHelper.findField(
                        net.minecraft.entity.passive.EntityWolf.class, "field_70928_h");
            }
            return wolfShaking.getBoolean(wolf);
        } catch (RuntimeException | IllegalAccessException e) {
            return false;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void fall(LivingFallEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        if (!event.isCanceled() && event.getDistance() > 0.0F && !e.world.isRemote) {
            // 1.19 skips the event on wool; 1.20 passes the block landed on, which wool and carpets dampen.
            IBlockState ground = e.world.getBlockState(new BlockPos(e.posX, e.posY - 0.2D, e.posZ));
            emit(e.world, GameEvent.HIT_GROUND, at(e), e, ground.getMaterial() == Material.AIR ? null : ground);
        }
    }

    // --- blocks ------------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void place(BlockEvent.PlaceEvent event) {
        if (!event.isCanceled() && !changedInPlace(event)) {
            handled(event.getWorld(), event.getPos());
            if (event instanceof BlockEvent.MultiPlaceEvent) {
                for (net.minecraftforge.common.util.BlockSnapshot snap : ((BlockEvent.MultiPlaceEvent) event).getReplacedBlockSnapshots()) {
                    handled(event.getWorld(), snap.getPos());
                }
            }
            GameEvents.emit(event.getWorld(), GameEvent.BLOCK_PLACE, event.getPos(), GameEventContext.of(event.getPlayer(), event.getPlacedBlock()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void breakBlock(BlockEvent.BreakEvent event) {
        if (!event.isCanceled()) {
            handled(event.getWorld(), event.getPos());
            GameEvents.emit(event.getWorld(), GameEvent.BLOCK_DESTROY, event.getPos(), GameEventContext.of(event.getPlayer(), event.getState()));
        }
    }

    static boolean changedInPlace(BlockEvent.PlaceEvent event) {
        EntityPlayer p = event.getPlayer();
        if (p == null || event.getHand() == null || p.getHeldItem(event.getHand()).getItem() instanceof ItemBlock) {
            return false;
        }
        Material replaced = event.getBlockSnapshot().getReplacedBlock().getMaterial();
        return replaced != Material.AIR && !replaced.isLiquid() && !replaced.isReplaceable();
    }

    public static void alreadyEmitted(World world, BlockPos pos) {
        handled(world, pos);
    }

    private static void handled(World world, BlockPos pos) {
        if (world.isRemote) {
            return;
        }
        Set<BlockPos> set = HANDLED.get(world);
        if (set == null) {
            set = new HashSet<BlockPos>();
            HANDLED.put(world, set);
        }
        set.add(pos.toImmutable());
    }

    private static boolean wasHandled(World world, BlockPos pos) {
        Set<BlockPos> set = HANDLED.get(world);
        return set != null && set.contains(pos);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        if (world.isRemote || event.isCanceled() || !GameEvents.active()) {
            return;
        }
        BlockPos pos = event.getPos();
        CLICKS.add(new Click(world, event.getEntityPlayer(), pos, world.getBlockState(pos), event.getItemStack()));
        LAST_CLICK.put(event.getEntityPlayer(), pos);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getWorld().isRemote && !event.isCanceled() && GameEvents.active() && placesEntity(event.getItemStack())) {
            EntityPlayer p = event.getEntityPlayer();
            CLICKS.add(new Click(event.getWorld(), p, new BlockPos(p), event.getWorld().getBlockState(new BlockPos(p)), event.getItemStack()));
        }
    }

    private static boolean placesEntity(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof ItemBoat || stack.getItem() instanceof ItemMinecart
                || stack.getItem() instanceof ItemArmorStand || stack.getItem() instanceof ItemHangingEntity
                || stack.getItem() instanceof ItemEndCrystal || stack.getItem() instanceof ItemMonsterPlacer
                || placedByBackport(stack));
    }

    private static boolean placedByBackport(ItemStack stack) {
        for (Predicate<ItemStack> p : ENTITY_PLACERS) {
            if (p.test(stack)) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        PISTONS.clear();
        List<Entity> joined = new ArrayList<Entity>(JOINED);
        JOINED.clear();
        if (!CLICKS.isEmpty()) {
            clicks(joined);
        }
        if (!HITS.isEmpty()) {
            hits();
        }
        if (!TOTEMS.isEmpty()) {
            totems();
        }
        if (!DOUSED.isEmpty()) {
            doused();
        }
        HANDLED.clear();
    }

    private static void clicks(List<Entity> joined) {
        List<Click> clicks = new ArrayList<Click>(CLICKS);
        CLICKS.clear();
        Set<BlockPos> done = new HashSet<BlockPos>();
        for (Click c : clicks) {
            IBlockState now = c.world.getBlockState(c.pos);
            boolean used = c.used() || c.player.capabilities.isCreativeMode;
            if (placesEntity(c.heldCopy) && used) {
                emit(c.world, GameEvent.ENTITY_PLACE, new Vec3d(c.pos).add(0.5D, 1.0D, 0.5D), c.player, null);
                continue;
            }
            if (c.heldCopy.getItem() == Items.ENDER_EYE) {
                continue; // an eye into an end portal frame is not heard (1.19's EnderEyeItem posts nothing)
            }
            if (isBoneMeal(c.heldCopy)) {
                // 1.20.2's BoneMealItem.useOn: item_interact_finish from the player; the plant itself grows silently
                // (1.19 posts nothing).
                if ((c.used() || c.player.capabilities.isCreativeMode && now != c.before) && GameEvents.isAtLeast("1.20")) {
                    emit(c.world, GameEvent.ITEM_INTERACT_FINISH, at(c.player), c.player, null);
                }
                continue;
            }
            if (used && !(c.heldCopy.getItem() instanceof ItemBlock)) {
                Entity placed = placedNear(joined, c);
                if (placed != null) {
                    // An item placing an entity its class does not tell (a cushion, another mod's boat).
                    joined.remove(placed);
                    emit(c.world, GameEvent.ENTITY_PLACE, at(placed), c.player, null);
                    continue;
                }
            }
            if (now == c.before || wasHandled(c.world, c.pos) || !done.add(c.pos)) {
                continue; // unchanged, or a place or break event (or the mod itself) already posted it
            }
            if (now.getBlock() != c.before.getBlock()) {
                // Placed or broken: Forge's own events covered it. Otherwise one block became another in place,
                // which 1.19 posts as a block change: stripping a log, tilling, making a path, a daylight detector.
                if (swapped(c, now)) {
                    GameEvents.emit(c.world, GameEvent.BLOCK_CHANGE, c.pos, GameEventContext.of(c.player, now));
                }
                continue;
            }
            GameEvent event2 = changeEvent(c.before, now);
            if (event2 != null) {
                GameEvents.emit(c.world, event2, c.pos, GameEventContext.of(c.player, now));
            }
        }
    }

    private static boolean swapped(Click c, IBlockState now) {
        Material before = c.before.getMaterial();
        Material after = now.getMaterial();
        return before != Material.AIR && after != Material.AIR && !before.isLiquid() && !after.isLiquid();
    }

    static boolean isBoneMeal(ItemStack stack) {
        return stack.getItem() == Items.DYE && net.minecraft.item.EnumDyeColor.byDyeDamage(stack.getMetadata())
                == net.minecraft.item.EnumDyeColor.WHITE;
    }

    private static Entity placedNear(List<Entity> joined, Click c) {
        Vec3d center = new Vec3d(c.pos).add(0.5D, 0.5D, 0.5D);
        for (Entity e : joined) {
            if (e.world == c.world && !e.isDead && e.getDistanceSq(center.x, center.y, center.z) <= 4.0D) {
                return e;
            }
        }
        return null;
    }

    private static boolean placeable(Entity e) {
        return !(e instanceof EntityLivingBase) && !(e instanceof EntityItem) && !(e instanceof EntityXPOrb)
                && !(e instanceof IProjectile) && !(e instanceof net.minecraft.entity.effect.EntityWeatherEffect)
                && !(e instanceof EntityFallingBlock) && !(e instanceof EntityTNTPrimed) && !(e instanceof EntityFireworkRocket)
                && !(e instanceof EntityEnderEye) && !(e instanceof EntityFishHook) && !(e instanceof EntityAreaEffectCloud)
                && !(e instanceof EntityLeashKnot) && !(e instanceof EntityEvokerFangs);
    }

    private static void hits() {
        List<Hit> hits = new ArrayList<Hit>(HITS);
        HITS.clear();
        Set<Entity> done = Collections.newSetFromMap(new java.util.IdentityHashMap<Entity, Boolean>());
        for (Hit h : hits) {
            Entity t = h.target;
            if (!done.add(t)) {
                continue;
            }
            boolean vehicle = t instanceof EntityBoat || t instanceof EntityMinecart;
            if (vehicle) {
                emit(t.world, GameEvent.ENTITY_DAMAGE, at(t), h.attacker, null);
                if (t.isDead && GameEvents.isAtLeast("1.20")) {
                    emit(t.world, GameEvent.ENTITY_DIE, at(t), t, null);
                }
            } else if (t.isDead) {
                emit(t.world, GameEvent.ENTITY_DIE, at(t), t, null);
            } else if (h.framed && ((EntityItemFrame) t).getDisplayedItem().isEmpty()) {
                emit(t.world, GameEvent.BLOCK_CHANGE, at(t), h.attacker, null);
            } else if (t instanceof EntityArmorStand) {
                emit(t.world, GameEvent.ENTITY_DAMAGE, at(t), h.attacker, null);
            }
        }
    }

    private static boolean followsHits(Entity e) {
        return !(e instanceof EntityLivingBase) || e instanceof EntityArmorStand;
    }

    private static void hit(Entity target, Entity attacker) {
        if (target != null && !target.isDead && !target.world.isRemote && followsHits(target) && GameEvents.active()) {
            HITS.add(new Hit(target, attacker));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void attack(AttackEntityEvent event) {
        if (!event.isCanceled()) {
            hit(event.getTarget(), event.getEntityPlayer());
        }
    }

    private static void totems() {
        Map<EntityPlayerMP, Integer> pending = new java.util.HashMap<EntityPlayerMP, Integer>(TOTEMS);
        TOTEMS.clear();
        for (Map.Entry<EntityPlayerMP, Integer> en : pending.entrySet()) {
            EntityPlayerMP p = en.getKey();
            if (!p.isDead && p.getHealth() > 0.0F && totemsHeld(p) < en.getValue()) {
                emit(p.world, GameEvent.ITEM_INTERACT_FINISH, at(p), p, null);
            }
        }
    }

    private static int totemsHeld(EntityLivingBase e) {
        int n = 0;
        for (ItemStack s : new ItemStack[] {e.getHeldItemMainhand(), e.getHeldItemOffhand()}) {
            if (s.getItem() == Items.TOTEM_OF_UNDYING) {
                n += s.getCount();
            }
        }
        return n;
    }

    private static void doused() {
        List<Object[]> doused = new ArrayList<Object[]>(DOUSED);
        DOUSED.clear();
        for (Object[] d : doused) {
            World world = (World) d[0];
            BlockPos pos = (BlockPos) d[1];
            if (world.getBlockState(pos).getBlock() != net.minecraft.init.Blocks.FIRE) {
                GameEvents.emit(world, GameEvent.BLOCK_DESTROY, pos, GameEventContext.of((Entity) d[2],
                        net.minecraft.init.Blocks.FIRE.getDefaultState()));
            }
        }
    }

    static GameEvent changeEvent(IBlockState before, IBlockState now) {
        Block block = now.getBlock();
        if (block instanceof BlockDoor || block instanceof BlockTrapDoor || block instanceof BlockFenceGate) {
            Boolean open = bool(now, "open");
            if (open != null && !open.equals(bool(before, "open"))) {
                return open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE;
            }
        }
        if (block instanceof BlockButton || block instanceof BlockLever) {
            Boolean powered = bool(now, "powered");
            if (powered != null && !powered.equals(bool(before, "powered"))) {
                return powered ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE;
            }
        }
        if (block instanceof BlockJukebox) {
            return now.getValue(BlockJukebox.HAS_RECORD) ? GameEvent.JUKEBOX_PLAY : GameEvent.JUKEBOX_STOP_PLAY;
        }
        return GameEvent.BLOCK_CHANGE;
    }

    private static Boolean bool(IBlockState state, String name) {
        for (IProperty<?> p : state.getPropertyKeys()) {
            if (p instanceof PropertyBool && p.getName().equals(name)) {
                return state.getValue((PropertyBool) p);
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void containerOpen(PlayerContainerEvent.Open event) {
        EntityPlayer p = event.getEntityPlayer();
        if (!p.world.isRemote) {
            containerEvent(p, GameEvent.CONTAINER_OPEN);
        }
    }

    @SubscribeEvent
    public static void containerClose(PlayerContainerEvent.Close event) {
        EntityPlayer p = event.getEntityPlayer();
        if (!p.world.isRemote && event.getContainer() != p.inventoryContainer) {
            containerEvent(p, GameEvent.CONTAINER_CLOSE);
        }
    }

    private static void containerEvent(EntityPlayer p, GameEvent event) {
        BlockPos clicked = LAST_CLICK.get(p);
        TileEntity tile = clicked != null && clicked.distanceSq(p.getPosition()) < 100 ? p.world.getTileEntity(clicked) : null;
        if (tile != null) {
            GameEvents.emit(p.world, event, clicked, GameEventContext.of(p, p.world.getBlockState(clicked)));
        } else {
            emit(p.world, event, at(p), p, null);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void note(NoteBlockEvent.Play event) {
        if (!event.isCanceled()) {
            GameEvents.emit(event.getWorld(), GameEvent.NOTE_BLOCK_PLAY, event.getPos(), GameEventContext.NONE);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void neighborNotify(BlockEvent.NeighborNotifyEvent event) {
        World world = event.getWorld();
        if (world.isRemote || event.isCanceled()) {
            return;
        }
        BlockPos pos = event.getPos();
        IBlockState state = event.getState();
        if (GameEvents.active() && !wasHandled(world, pos)) {
            mobPlaced(world, pos, state);
        }
        if (state.getBlock() instanceof BlockPistonBase) {
            if (state.getValue(BlockPistonBase.EXTENDED) && PISTONS.add(pos.toImmutable())) {
                GameEvents.emit(world, GameEvent.PISTON_EXTEND, pos, GameEventContext.NONE);
            }
            return;
        }
        net.minecraft.world.chunk.Chunk chunk = com.canoestudio.retrofuturecore.util.NearStates.chunk(world, pos);
        for (EnumFacing f : EnumFacing.values()) {
            BlockPos base = pos.offset(f);
            IBlockState s = com.canoestudio.retrofuturecore.util.NearStates.state(world, chunk, base);
            if (s.getBlock() instanceof BlockPistonBase && s.getValue(BlockDirectional.FACING) == f.getOpposite()
                    && !s.getValue(BlockPistonBase.EXTENDED) && PISTONS.add(base.toImmutable())) {
                GameEvents.emit(world, GameEvent.PISTON_CONTRACT, base, GameEventContext.NONE);
            }
        }
    }

    private static void mobPlaced(World world, BlockPos pos, IBlockState state) {
        Block block = state.getBlock();
        AxisAlignedBB near = new AxisAlignedBB(pos).grow(1.0D);
        if (block == Blocks.SNOW_LAYER) {
            for (EntitySnowman golem : world.getEntitiesWithinAABB(EntitySnowman.class, near)) {
                if (trailsAt(golem, pos)) {
                    GameEvents.emit(world, GameEvent.BLOCK_PLACE, pos, GameEventContext.of(golem, state));
                    return;
                }
            }
        } else if (block instanceof BlockCrops && state == block.getDefaultState()) {
            List<EntityVillager> villagers = world.getEntitiesWithinAABB(EntityVillager.class, near);
            if (!villagers.isEmpty()) {
                GameEvents.emit(world, GameEvent.BLOCK_PLACE, pos, GameEventContext.of(villagers.get(0), state));
            }
        }
    }

    private static boolean trailsAt(EntitySnowman golem, BlockPos pos) {
        for (int l = 0; l < 4; ++l) {
            int x = MathHelper.floor(golem.posX + (double) ((float) (l % 2 * 2 - 1) * 0.25F));
            int y = MathHelper.floor(golem.posY);
            int z = MathHelper.floor(golem.posZ + (double) ((float) (l / 2 % 2 * 2 - 1) * 0.25F));
            if (pos.getX() == x && pos.getY() == y && pos.getZ() == z) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void explode(ExplosionEvent.Detonate event) {
        Vec3d p = event.getExplosion().getPosition();
        GameEvents.emit(event.getWorld(), GameEvent.EXPLODE, p, GameEventContext.of(event.getExplosion().getExplosivePlacedBy()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void bucket(FillBucketEvent event) {
        RayTraceResult hit = event.getTarget();
        if (event.isCanceled() || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK || event.getWorld().isRemote) {
            return;
        }
        boolean empty = event.getEmptyBucket().getItem() == Items.BUCKET;
        BlockPos pos = empty ? hit.getBlockPos() : hit.getBlockPos().offset(hit.sideHit);
        GameEvents.emit(event.getWorld(), empty ? GameEvent.FLUID_PICKUP : GameEvent.FLUID_PLACE, pos, GameEventContext.of(event.getEntityPlayer()));
    }

    // --- entities ----------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void interactEntity(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || event.getWorld().isRemote) {
            return;
        }
        Entity target = event.getTarget();
        ItemStack held = event.getItemStack();
        if (held.getItem() instanceof ItemShears && target instanceof IShearable
                && ((IShearable) target).isShearable(held, event.getWorld(), new BlockPos(target))) {
            emit(event.getWorld(), GameEvent.SHEAR, at(target), event.getEntityPlayer(), null);
        } else if (target instanceof EntityItemFrame) {
            // 1.19's ItemFrame.interact: putting an item in or turning it is a block change; an empty hand at an
            // empty frame does nothing.
            if (!held.isEmpty() || !((EntityItemFrame) target).getDisplayedItem().isEmpty()) {
                emit(event.getWorld(), GameEvent.BLOCK_CHANGE, at(target), event.getEntityPlayer(), null);
            }
        } else {
            emit(event.getWorld(), GameEvent.ENTITY_INTERACT, at(target), event.getEntityPlayer(), null);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damage(LivingDamageEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        if (!event.isCanceled() && event.getAmount() > 0.0F && !e.world.isRemote) {
            emit(e.world, GameEvent.ENTITY_DAMAGE, at(e), event.getSource().getTrueSource(), null);
            if (e instanceof EntityPlayerMP && event.getAmount() >= e.getHealth() && totemsHeld(e) > 0 && GameEvents.isAtLeast("1.20")) {
                // Whether the totem saved them is known once the hit is over (totems()).
                TOTEMS.put((EntityPlayerMP) e, totemsHeld(e));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        if (!event.isCanceled() && !e.world.isRemote) {
            emit(e.world, GameEvent.ENTITY_DIE, at(e), e, null);
        }
    }

    @SubscribeEvent
    public static void useStart(LivingEntityUseItemEvent.Start event) {
        EntityLivingBase e = event.getEntityLiving();
        if (!e.world.isRemote) {
            emit(e.world, GameEvent.ITEM_INTERACT_START, at(e), e, null);
        }
    }

    @SubscribeEvent
    public static void useFinish(LivingEntityUseItemEvent.Finish event) {
        EntityLivingBase e = event.getEntityLiving();
        if (e.world.isRemote) {
            return;
        }
        EnumAction action = event.getItem().getItemUseAction();
        if (action == EnumAction.EAT) {
            emit(e.world, GameEvent.EAT, at(e), e, null);
        } else if (action == EnumAction.DRINK) {
            emit(e.world, GameEvent.DRINK, at(e), e, null);
        }
        if (event.getItem().getItem() == Items.CHORUS_FRUIT) {
            // 1.19's ChorusFruitItem: teleport at where the eater stood, when the teleport worked.
            Vec3d from = CHORUS.remove(e);
            if (from != null && from.squareDistanceTo(at(e)) > 1.0E-6D) {
                emit(e.world, GameEvent.TELEPORT, from, e, null);
            }
        }
        if (!"applied".equals(com.canoestudio.retrofuturecore.asm.Asm.state("P83"))) {
            // Without P83 only finished uses are heard (P83 posts it for every stop, as 1.19 does).
            emit(e.world, GameEvent.ITEM_INTERACT_FINISH, at(e), e, null);
        }
    }

    @SubscribeEvent
    public static void useTick(LivingEntityUseItemEvent.Tick event) {
        EntityLivingBase e = event.getEntityLiving();
        if (!e.world.isRemote && event.getDuration() <= 1 && event.getItem().getItem() == Items.CHORUS_FRUIT && GameEvents.active()) {
            CHORUS.put(e, at(e));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void equip(LivingEquipmentChangeEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        if (e.world.isRemote || e.ticksExisted < 2) {
            return;
        }
        if (GameEvents.isAtLeast("1.20")) {
            equip120(e, event.getSlot(), event.getFrom(), event.getTo());
            return;
        }
        if (event.getSlot().getSlotType() != EntityEquipmentSlot.Type.ARMOR || event.getTo().isEmpty()) {
            return;
        }
        emit(e.world, GameEvent.EQUIP, at(e), e, null);
    }

    private static void equip120(EntityLivingBase e, EntityEquipmentSlot slot, ItemStack from, ItemStack to) {
        if ((from.isEmpty() && to.isEmpty()) || ItemStack.areItemStacksEqual(from, to)) {
            return;
        }
        if (e instanceof EntityPlayer && (((EntityPlayer) e).isSpectator() || slot.getSlotType() != EntityEquipmentSlot.Type.ARMOR)) {
            return;
        }
        emit(e.world, isWorn(to) ? GameEvent.EQUIP : GameEvent.UNEQUIP, at(e), e, null);
    }

    private static final java.lang.reflect.Field TICKS_ELYTRA_FLYING =
            net.minecraftforge.fml.common.ObfuscationReflectionHelper.findField(EntityLivingBase.class, "field_184629_bo");

    private static int ticksElytraFlying(EntityLivingBase e) {
        try {
            return TICKS_ELYTRA_FLYING.getInt(e);
        } catch (IllegalAccessException ex) {
            return 0;
        }
    }

    static boolean isWorn(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        net.minecraft.item.Item item = stack.getItem();
        return item instanceof ItemArmor || item instanceof ItemElytra || item instanceof ItemSkull || item instanceof ItemShield
                || item == net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.PUMPKIN)
                || item.getEquipmentSlot(stack) != null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mount(EntityMountEvent event) {
        World world = event.getWorldObj();
        if (event.isCanceled() || world == null || world.isRemote || !GameEvents.isAtLeast("1.20")
                || event.getEntityBeingMounted() == null) {
            return;
        }
        emit(world, event.isMounting() ? GameEvent.ENTITY_MOUNT : GameEvent.ENTITY_DISMOUNT, at(event.getEntityBeingMounted()),
                event.getEntityMounting(), null);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void teleport(EnderTeleportEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        if (!event.isCanceled() && !e.world.isRemote) {
            emit(e.world, GameEvent.TELEPORT, at(e), e, null);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void join(EntityJoinWorldEvent event) {
        Entity e = event.getEntity();
        World world = event.getWorld();
        if (event.isCanceled() || world.isRemote || e.ticksExisted > 0) {
            return;
        }
        if (FROM_SPAWNERS.remove(e)) {
            // 1.19's BaseSpawner: entity_place at the mob it spawned.
            emit(world, GameEvent.ENTITY_PLACE, at(e), e, null);
        }
        if (GameEvents.active() && placeable(e)) {
            JOINED.add(e);
        }
        if (e instanceof EntityEnderEye) {
            // 1.19's EnderEyeItem.use: projectile_shoot at the thrower (1.12.2's eye has no owner; it starts at
            // the thrower's middle).
            EntityPlayer thrower = world.getClosestPlayer(e.posX, e.posY, e.posZ, 2.0D, false);
            if (thrower != null) {
                emit(world, GameEvent.PROJECTILE_SHOOT, at(thrower), thrower, null);
            }
        } else if (e instanceof EntityEvokerFangs || e instanceof EntityVex) {
            // 1.20.2's Evoker spells: entity_place for each fang and vex, the evoker as the source.
            Entity caster = e instanceof EntityVex ? ((EntityVex) e).getOwner() : ((EntityEvokerFangs) e).getCaster();
            if (caster instanceof EntityEvoker && GameEvents.isAtLeast("1.20")) {
                emit(world, GameEvent.ENTITY_PLACE, at(e), caster, null);
            }
        }
        if (e instanceof IProjectile) {
            Entity owner = e instanceof EntityArrow ? ((EntityArrow) e).shootingEntity
                    : e instanceof EntityThrowable ? ((EntityThrowable) e).getThrower() : null;
            if (owner != null) {
                emit(world, GameEvent.PROJECTILE_SHOOT, at(e), owner, null);
            }
        } else if (e instanceof EntityTNTPrimed && ((EntityTNTPrimed) e).getFuse() >= 79) {
            emit(world, GameEvent.PRIME_FUSE, at(e), ((EntityTNTPrimed) e).getTntPlacedBy(), null);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void impact(ProjectileImpactEvent event) {
        Entity e = event.getEntity();
        if (!event.isCanceled() && !e.world.isRemote && event.getRayTraceResult() != null) {
            RayTraceResult result = event.getRayTraceResult();
            Vec3d hit = result.hitVec;
            emit(e.world, GameEvent.PROJECTILE_LAND, hit != null ? hit : at(e), e, null);
            if (result.typeOfHit == RayTraceResult.Type.ENTITY) {
                hit(result.entityHit, owner(e));
            } else if (result.typeOfHit == RayTraceResult.Type.BLOCK && e instanceof EntityPotion && isWater((EntityPotion) e)
                    && GameEvents.isAtLeast("1.20")) {
                // 1.12.2's EntityPotion.onImpact puts out fire at the block it hit, and beside it.
                BlockPos at = result.getBlockPos().offset(result.sideHit);
                for (BlockPos p : new BlockPos[] {at, at.north(), at.south(), at.east(), at.west()}) {
                    if (e.world.getBlockState(p).getBlock() == Blocks.FIRE) {
                        DOUSED.add(new Object[] {e.world, p, e});
                    }
                }
            }
        }
    }

    private static boolean isWater(EntityPotion potion) {
        ItemStack stack = potion.getPotion();
        return net.minecraft.potion.PotionUtils.getPotionFromItem(stack) == net.minecraft.init.PotionTypes.WATER
                && net.minecraft.potion.PotionUtils.getEffectsFromStack(stack).isEmpty();
    }

    private static Entity owner(Entity projectile) {
        return projectile instanceof EntityArrow ? ((EntityArrow) projectile).shootingEntity
                : projectile instanceof EntityThrowable ? ((EntityThrowable) projectile).getThrower() : projectile;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void spawnerSpawn(LivingSpawnEvent.SpecialSpawn event) {
        if (event.getSpawner() != null && !event.getWorld().isRemote && GameEvents.active()) {
            FROM_SPAWNERS.add(event.getEntityLiving());
        }
    }

    @SubscribeEvent
    public static void worldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.world instanceof WorldServer) || event.world.weatherEffects.isEmpty()) {
            return;
        }
        for (Entity bolt : event.world.weatherEffects) {
            if (bolt instanceof EntityLightningBolt && BOLTS.add(bolt)) {
                emit(event.world, GameEvent.LIGHTNING_STRIKE, at(bolt), null, null);
            }
        }
    }
}
