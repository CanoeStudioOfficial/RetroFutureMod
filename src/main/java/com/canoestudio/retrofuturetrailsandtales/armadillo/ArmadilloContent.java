package com.canoestudio.retrofuturetrailsandtales.armadillo;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.Content;

import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class ArmadilloContent {

    public static final int ARMADILLO_ID = 15;
    public static final ResourceLocation BRUSH_ID = Content.id("brush");

    private static final List<SoundEvent> SOUNDS = new ArrayList<SoundEvent>();
    public static final SoundEvent AMBIENT = sound("entity.armadillo.ambient");
    public static final SoundEvent BRUSH = sound("entity.armadillo.brush");
    public static final SoundEvent DEATH = sound("entity.armadillo.death");
    public static final SoundEvent EAT = sound("entity.armadillo.eat");
    public static final SoundEvent HURT = sound("entity.armadillo.hurt");
    public static final SoundEvent HURT_REDUCED = sound("entity.armadillo.hurt_reduced");
    public static final SoundEvent LAND = sound("entity.armadillo.land");
    public static final SoundEvent PEEK = sound("entity.armadillo.peek");
    public static final SoundEvent ROLL = sound("entity.armadillo.roll");
    public static final SoundEvent SCUTE_DROP = sound("entity.armadillo.scute_drop");
    public static final SoundEvent STEP = sound("entity.armadillo.step");
    public static final SoundEvent UNROLL_FINISH = sound("entity.armadillo.unroll_finish");
    public static final SoundEvent UNROLL_START = sound("entity.armadillo.unroll_start");

    public static Item scute;

    private ArmadilloContent() {
    }

    public static boolean enabled() {
        return ModConfig.armadillos.enabled;
    }

    private static SoundEvent sound(String name) {
        SoundEvent e = new SoundEvent(Content.id(name)).setRegistryName(Content.id(name));
        SOUNDS.add(e);
        return e;
    }

    public static boolean isBrush(ItemStack stack) {
        return !stack.isEmpty() && BRUSH_ID.equals(stack.getItem().getRegistryName());
    }

    public static void preInit() {
        if (enabled()) {
            LootTableList.register(EntityArmadillo.SHED_LOOT);
            LootTableList.register(EntityArmadillo.BRUSH_LOOT);
        }
    }

    public static void init() {
        if (!enabled()) {
            return;
        }
        ArmadilloSpawns.addAll();
        registerBrushDispensing();
    }

    // ------------------------------------------------------------------ registry events

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (enabled()) {
            scute = Content.item(event.getRegistry(), "armadillo_scute", new Item());
        }
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!enabled()) {
            return;
        }
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityArmadillo.class)
                .id(Content.id("armadillo"), ARMADILLO_ID).name(RetroFutureTrailsAndTales.MOD_ID + ".armadillo")
                .tracker(80, 3, true).egg(11366765, 8538184).build());
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (!enabled()) {
            return;
        }
        for (SoundEvent e : SOUNDS) {
            event.getRegistry().register(e);
        }
    }

    // ------------------------------------------------------------------ world events

    @SubscribeEvent
    public static void spiderJoins(EntityJoinWorldEvent event) {
        if (!enabled() || event.getWorld().isRemote || !(event.getEntity() instanceof EntitySpider)) {
            return;
        }
        EntitySpider spider = (EntitySpider) event.getEntity();
        spider.tasks.addTask(2, new EntityAIAvoidEntity<EntityArmadillo>(spider, EntityArmadillo.class,
                a -> a != null && !a.isScared(), 6.0F, 1.0D, 1.2D));
    }

    @SubscribeEvent
    public static void checkSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (!(event.getEntity() instanceof EntityArmadillo) || event.getSpawner() != null || event.getResult() != Event.Result.DEFAULT) {
            return;
        }
        EntityArmadillo armadillo = (EntityArmadillo) event.getEntity();
        // Forge 1.12 asks before world-gen spawning places the mob (it is still at 0, 0, 0 then): put it where the
        // event says first, as 1.13+ does, so the test reads the right blocks and loads no chunk near the origin.
        if (armadillo.posX != event.getX() || armadillo.posY != event.getY() || armadillo.posZ != event.getZ()) {
            armadillo.setPosition(event.getX(), event.getY(), event.getZ());
        }
        if (!armadillo.getCanSpawnHere()) {
            event.setResult(Event.Result.DENY);
        }
    }

    // ------------------------------------------------------------------ the dispenser's brush

    private static void registerBrushDispensing() {
        Item brush = ForgeRegistries.ITEMS.getValue(BRUSH_ID);
        if (brush == null || !BRUSH_ID.equals(brush.getRegistryName())) {
            return;
        }
        IBehaviorDispenseItem previous = BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.getObject(brush);
        boolean hasPrevious = previous != null && previous != IBehaviorDispenseItem.DEFAULT_BEHAVIOR
                && previous.getClass() != net.minecraft.dispenser.BehaviorDefaultDispenseItem.class;
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(brush, new BrushDispenseBehavior(hasPrevious ? previous : null));
    }

    static final class BrushDispenseBehavior implements IBehaviorDispenseItem {
        private final IBehaviorDispenseItem previous;
        private final Brushing brushing = new Brushing();

        BrushDispenseBehavior(IBehaviorDispenseItem previous) {
            this.previous = previous;
        }

        @Override
        public ItemStack dispense(IBlockSource source, ItemStack stack) {
            if (this.previous != null && armadillos(source).isEmpty()) {
                return this.previous.dispense(source, stack);
            }
            return this.brushing.dispense(source, stack);
        }
    }

    static List<EntityArmadillo> armadillos(IBlockSource source) {
        EnumFacing facing = source.getBlockState().getValue(BlockDispenser.FACING);
        BlockPos pos = source.getBlockPos().offset(facing);
        return source.getWorld().getEntitiesWithinAABB(EntityArmadillo.class, new AxisAlignedBB(pos),
                e -> e != null && e.isEntityAlive());
    }

    static final class Brushing extends Bootstrap.BehaviorDispenseOptional {
        @Override
        protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
            this.successful = false;
            for (EntityArmadillo armadillo : armadillos(source)) {
                if (armadillo.brushOffScute(null)) {
                    this.successful = true;
                    if (stack.attemptDamageItem(16, source.getWorld().rand, null)) {
                        stack.shrink(1);
                        stack.setItemDamage(0);
                    }
                    return stack;
                }
            }
            return stack;
        }
    }
}
