package com.canoestudio.retrofuturelushcave.lush;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;
import com.canoestudio.retrofuturelushcave.ModConfig;
import com.canoestudio.retrofuturelushcave.common.CaveRegions;
import com.canoestudio.retrofuturelushcave.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class LushCaveGenerator implements IWorldGenerator {

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (com.canoestudio.retrofuturelushcave.terrain.ModernTerrain.owns(world)) {
            return; // the 1.18 terrain places its own
        }
        // Superflat: glow lichen only with decoration (1.17 and 1.18 put it in every Overworld biome); never the lush
        // caves, a cave biome's features, since a superflat world is all its preset's biome.
        if (world.provider.getDimension() != 0 || !com.canoestudio.retrofuturecore.worldgen.FlatWorlds.decoration(world)) {
            return;
        }
        boolean flat = com.canoestudio.retrofuturecore.worldgen.FlatWorlds.isFlat(world);
        int x0 = chunkX * 16 + 8, z0 = chunkZ * 16 + 8;
        if (ModConfig.caves.lushRegions && !flat) {
            decorate(world, random, x0, z0, world.getSeed());
            if (ModConfig.lush.azaleaTrees) {
                rootedTrees(world, random, x0, z0, world.getSeed());
            }
        }
        if (ModConfig.lush.glowLichen) {
            lichen(world, random, x0, z0);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Lush caves

    public static int decorate(World world, Random random, int x0, int z0, long seed) {
        if (!LushRegions.mayContain(seed, x0, z0, 4, 124)) {
            return 0;
        }
        List<BlockPos> floors = new ArrayList<BlockPos>(), ceilings = new ArrayList<BlockPos>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                int top = Math.min(world.getHeight(x, z) - 4, 124);
                boolean wasAir = false;
                IBlockState below = world.getBlockState(m.setPos(x, 3, z));
                for (int y = 4; y <= top; y++) {
                    IBlockState here = world.getBlockState(m.setPos(x, y, z));
                    boolean air = here.getBlock() == Blocks.AIR;
                    if (air && !wasAir && Soil.lushReplaceable(below) && LushRegions.isLush(seed, x, y, z)) {
                        floors.add(new BlockPos(x, y, z));
                    } else if (!air && wasAir && Soil.lushReplaceable(here) && LushRegions.isLush(seed, x, y - 1, z)) {
                        ceilings.add(new BlockPos(x, y - 1, z));
                    }
                    wasAir = air;
                    below = here;
                }
            }
        }
        for (BlockPos air : floors) {
            floor(world, random, air, seed);
        }
        for (BlockPos air : ceilings) {
            ceiling(world, random, air, seed);
        }
        return floors.size() + ceilings.size();
    }

    public static int rootedTrees(World world, Random random, int x0, int z0, long seed) {
        int tries = 1 + random.nextInt(2), placed = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int t = 0; t < tries; t++) {
            int x = x0 + random.nextInt(16), z = z0 + random.nextInt(16), y = random.nextInt(256);
            // EnvironmentScanPlacement.scanningFor(UP, solid, only in air, 12), then one down.
            if (!world.isAirBlock(m.setPos(x, y, z))) {
                continue;
            }
            boolean found = false, outside = false;
            for (int i = 0; i < 12; i++) {
                if (world.getBlockState(m).getMaterial().isSolid()) {
                    found = true;
                    break;
                }
                m.move(EnumFacing.UP);
                if (m.getY() > 255) {
                    outside = true;
                    break;
                }
                if (!world.isAirBlock(m)) {
                    break;
                }
            }
            if (!found && !outside) {
                found = world.getBlockState(m).getMaterial().isSolid();
            }
            if (!found) {
                continue;
            }
            BlockPos origin = m.down();
            if (origin.getY() > world.getHeight(x, z) - CaveRegions.COVER || !LushRegions.isLush(seed, x, origin.getY(), z)) {
                continue;
            }
            if (rootedTree(world, random, origin, x0 - 8, z0 - 8)) {
                placed++;
            }
        }
        return placed;
    }

    private static void floor(World world, Random random, BlockPos air, long seed) {
        BlockPos ground = air.down();
        int x = air.getX(), z = air.getZ();
        double clay = LushRegions.patch(seed, 1, x, z, 9.0);
        if (clay > 0.60) {
            world.setBlockState(ground, Blocks.CLAY.getDefaultState(), 2);
            BlockPos under = ground.down();
            if (Soil.lushReplaceable(world.getBlockState(under))) {
                world.setBlockState(under, Blocks.CLAY.getDefaultState(), 2);
            }
            if (clay > 0.68 && holdsWater(world, ground)) {
                world.setBlockState(ground, Blocks.WATER.getDefaultState(), 2);
                // 1.18's clay pool with dripleaves: the dripleaf stands in the pool's water, which it keeps. Without
                // Fluidlogged API it could not keep it, and the pool would drain through it: no dripleaf then.
                if (random.nextFloat() < 0.1F && com.canoestudio.retrofuturecore.waterlog.Waterlogging.isAvailable()) {
                    dripleaf(world, random, ground);
                }
            } else if (random.nextFloat() < 0.1F) {
                dripleaf(world, random, air);
            }
        } else if (LushRegions.patch(seed, 2, x, z, 6.0) > 0.22) {
            world.setBlockState(ground, LushContent.moss.getDefaultState(), 2);
            if (random.nextFloat() < 0.7F) {
                BlockMoss.vegetation(world, random, air);
            }
        }
    }

    private static void dripleaf(World world, Random random, BlockPos at) {
        EnumFacing facing = EnumFacing.Plane.HORIZONTAL.random(random);
        if (random.nextInt(5) == 0) {
            if (BlockBigDripleaf.canReplace(world, at.up())) {
                LushContent.smallDripleaf.place(world, at, facing, 2);
            }
        } else {
            BlockBigDripleaf.placeTall(world, random, at, facing, 2);
        }
    }

    private static boolean airOrWater(World world, BlockPos pos) {
        IBlockState s = world.getBlockState(pos);
        return s.getBlock().isAir(s, world, pos)
                || (s.getBlock() == Blocks.WATER || s.getBlock() == Blocks.FLOWING_WATER) && s.getValue(net.minecraft.block.BlockLiquid.LEVEL) == 0;
    }

    private static boolean holdsWater(World world, BlockPos ground) {
        if (!solidOrWater(world, ground.down(), false)) {
            return false;
        }
        for (EnumFacing f : EnumFacing.Plane.HORIZONTAL) {
            if (!solidOrWater(world, ground.offset(f), true)) {
                return false;
            }
        }
        return true;
    }

    private static boolean solidOrWater(World world, BlockPos pos, boolean water) {
        IBlockState s = world.getBlockState(pos);
        return s.isNormalCube() || (water && s.getBlock() == Blocks.WATER);
    }

    private static boolean ceiling(World world, Random random, BlockPos air, long seed) {
        if (LushRegions.patch(seed, 3, air.getX(), air.getZ(), 6.0) <= 0.25) {
            return false;
        }
        world.setBlockState(air.up(), LushContent.moss.getDefaultState(), 2);
        if (!world.isAirBlock(air)) {
            return true;
        }
        float r = random.nextFloat();
        if (r < 0.12F) {
            vines(world, random, air);
        } else if (r < 0.135F) {
            world.setBlockState(air, LushContent.sporeBlossom.getDefaultState(), 2);
        }
        return true;
    }

    public static void vines(World world, Random random, BlockPos top) {
        int w = random.nextInt(15);
        int body = w < 2 ? random.nextInt(20) : w < 5 ? random.nextInt(3) : random.nextInt(7);
        int length = 0;
        // Leave the last air block above a floor free, so a vine never stands on the ground.
        while (length <= body && top.getY() - length > 1 && world.isAirBlock(top.down(length)) && world.isAirBlock(top.down(length + 1))) {
            length++;
        }
        for (int i = 0; i < length; i++) {
            boolean berries = random.nextInt(5) == 0;
            IBlockState s = i == length - 1
                    ? LushContent.caveVines.generated(random).withProperty(BlockCaveVines.BERRIES, berries)
                    : LushContent.caveVinesPlant.getDefaultState().withProperty(BlockCaveVines.BERRIES, berries);
            world.setBlockState(top.down(i), s, 2);
        }
    }

    public static boolean rootedTree(World world, Random random, BlockPos origin, int minX, int minZ) {
        if (!world.isAirBlock(origin)) {
            return false;
        }
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(origin);
        // RootSystemFeature.placeDirtAndTree: up at most 100 to a block a tree may take (air, water, leaves or a
        // replaceable plant) standing on azalea_grows_on, with air above (water allowed in the first block).
        for (int i = 0; i < 100 && m.getY() < 240; i++) {
            m.move(EnumFacing.UP);
            if (!treePosition(world.getBlockState(m)) || !azaleaGrowsOn(world.getBlockState(m.down()))
                    || !spaceForTree(world, m)) {
                continue;
            }
            IBlockState ground = world.getBlockState(m.down());
            if (ground.getMaterial() == Material.LAVA || !ground.getMaterial().isSolid()) {
                return false;
            }
            BlockPos base = m.toImmutable();
            if (dynamicAzaleas(world)) {
                // Dynamic Trees - Backport's azalea in the static one's place. Where it has no room nothing grows, as
                // in Dynamic Trees' own worldgen, and the roots go only under a tree.
                if (!growDynamicAzalea(world, base, random)) {
                    return false;
                }
            } else if (!AzaleaTree.grow(world, random, base, minX, minZ, 2, true)) {
                continue;
            }
            placeRoots(world, random, origin, base.getY(), minX, minZ);
            return true;
        }
        return false;
    }

    public static final String AZALEA_SPECIES = "dtbackport:azalea";

    public static boolean growDynamicAzalea(World world, BlockPos base, Random random) {
        return com.canoestudio.retrofuturecore.compat.DynamicTrees.grow(world, base, random, AZALEA_SPECIES)
                && dynamicBranch(world.getBlockState(base));
    }

    private static volatile java.lang.reflect.Method isBranch;
    private static volatile boolean isBranchLooked;

    private static boolean dynamicBranch(IBlockState s) {
        if (!isBranchLooked) {
            java.lang.reflect.Method m = null;
            try {
                m = Class.forName("com.ferreusveritas.dynamictrees.api.TreeHelper").getMethod("isBranch", IBlockState.class);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                m = null;
            }
            isBranch = m;
            isBranchLooked = true;
        }
        java.lang.reflect.Method m = isBranch;
        if (m != null) {
            try {
                return Boolean.TRUE.equals(m.invoke(null, s));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                // the name below
            }
        }
        net.minecraft.util.ResourceLocation id = s.getBlock().getRegistryName();
        return id != null && id.getPath().endsWith("branch");
    }

    private static volatile java.lang.reflect.Method dtActive;
    private static volatile boolean dtActiveLooked;

    public static boolean dynamicAzaleas(World world) {
        // Lush off: no azalea species of ours and no rooted dirt or hanging roots to place around one.
        if (!LushContent.enabled() || world == null || world.isRemote || !com.canoestudio.retrofuturecore.compat.DynamicTrees.loaded()
                || !net.minecraftforge.fml.common.Loader.isModLoaded("dtbackport")) {
            return false;
        }
        // Core grows an add-on's species wherever Dynamic Trees has a biome database for the dimension (its
        // DynamicTreesLink.active, which Core's release API does not expose); without that answer, assume it does.
        if (!dtActiveLooked) {
            java.lang.reflect.Method a = null;
            try {
                a = Class.forName("com.canoestudio.retrofuturecore.compat.DynamicTreesLink")
                        .getDeclaredMethod("active", World.class);
                a.setAccessible(true);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                a = null;
            }
            dtActive = a;
            dtActiveLooked = true;
        }
        java.lang.reflect.Method a = dtActive;
        if (a == null) {
            return true;
        }
        try {
            return Boolean.TRUE.equals(a.invoke(null, world));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return true;
        }
    }

    public static void placeRoots(World world, Random random, BlockPos origin, int treeY, int minX, int minZ) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int x = origin.getX(), z = origin.getZ();
        for (int y = origin.getY(); y < treeY - 1; y++) {
            for (int t = 0; t < 20; t++) {
                m.setPos(x + random.nextInt(3) - random.nextInt(3), y, z + random.nextInt(3) - random.nextInt(3));
                if (inside(m, minX, minZ) && rootReplaceable(world.getBlockState(m))) {
                    world.setBlockState(m, LushContent.rootedDirt.getDefaultState(), 2);
                }
            }
        }
        for (int t = 0; t < 20; t++) {
            m.setPos(x + random.nextInt(3) - random.nextInt(3), origin.getY() + random.nextInt(2) - random.nextInt(2),
                    z + random.nextInt(3) - random.nextInt(3));
            BlockPos up = m.up();
            if (inside(m, minX, minZ) && world.isAirBlock(m)
                    && world.getBlockState(up).getBlockFaceShape(world, up, EnumFacing.DOWN) == BlockFaceShape.SOLID) {
                world.setBlockState(m, LushContent.hangingRoots.getDefaultState(), 2);
            }
        }
    }

    private static boolean treePosition(IBlockState s) {
        Material mt = s.getMaterial();
        return s.getBlock() == Blocks.AIR || mt == Material.WATER || mt == Material.LEAVES
                || s.getBlock() == Blocks.TALLGRASS || s.getBlock() == Blocks.DEADBUSH || s.getBlock() == Blocks.VINE
                || s.getBlock() == Blocks.DOUBLE_PLANT || s.getBlock() == LushContent.hangingRoots
                || s.getBlock() instanceof BlockGlowLichen;
    }

    private static boolean azaleaGrowsOn(IBlockState s) {
        Block b = s.getBlock();
        return dirtTag(s) || b == Blocks.SAND || b == Blocks.HARDENED_CLAY || b == Blocks.STAINED_HARDENED_CLAY
                || b == Blocks.SNOW || b == newer()[3];
    }

    private static boolean dirtTag(IBlockState s) {
        if (Soil.dirt(s)) {
            return true;
        }
        Block b = s.getBlock();
        Block[] n = newer();
        return b != Blocks.AIR && (b == n[0] || b == n[1] || b == n[2]);
    }

    private static volatile Block[] newer;

    private static Block[] newer() {
        Block[] n = newer;
        if (n == null) {
            n = new Block[] {
                com.canoestudio.retrofuturecore.ownership.BlockOwnership.resolve("mud", "retrofuturethewildupdate"),
                com.canoestudio.retrofuturecore.ownership.BlockOwnership.resolve("muddy_mangrove_roots", "retrofuturethewildupdate"),
                com.canoestudio.retrofuturecore.ownership.BlockOwnership.resolve("pale_moss_block", "retrofuturetrickytrials"),
                Owners.ourBlock("powder_snow")};
            newer = n;
        }
        return n;
    }

    private static boolean spaceForTree(World world, BlockPos pos) {
        for (int i = 1; i <= 3; i++) {
            IBlockState s = world.getBlockState(pos.up(i));
            if (!(s.getBlock() == Blocks.AIR || i + 1 <= 2 && s.getMaterial() == Material.WATER)) {
                return false;
            }
        }
        return true;
    }

    private static boolean rootReplaceable(IBlockState s) {
        Block b = s.getBlock();
        return Soil.lushReplaceable(s) || dirtTag(s) || b == Blocks.HARDENED_CLAY || b == Blocks.STAINED_HARDENED_CLAY
                || b == Blocks.SNOW || b == newer()[3];
    }

    private static boolean inside(BlockPos p, int minX, int minZ) {
        return p.getX() >= minX && p.getX() < minX + 32 && p.getZ() >= minZ && p.getZ() < minZ + 32;
    }

    // ---------------------------------------------------------------------------------------------
    // Glow lichen

    public static int oceanFloor(World world, int x, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = world.getHeight(x, z) - 1; y >= 0; y--) {
            Material mat = world.getBlockState(m.setPos(x, y, z)).getMaterial();
            if (mat.blocksMovement() && mat != Material.LEAVES && mat != Material.WOOD && mat != Material.GOURD
                    && mat != Material.CACTUS && mat != Material.PLANTS && mat != Material.VINE) {
                return y + 1;
            }
        }
        return 0;
    }

    public static boolean lichenBase(IBlockState s) {
        Block b = s.getBlock();
        if (b == Blocks.STONE) {
            return true;
        }
        if (b == Blocks.AIR) {
            return false;
        }
        if (calcite == null) {
            calcite = Owners.ourBlock("calcite");
            dripstoneBlock = Owners.ourBlock("dripstone_block");
            if (calcite == null) {
                calcite = Blocks.AIR;
            }
            if (dripstoneBlock == null) {
                dripstoneBlock = Blocks.AIR;
            }
        }
        return Soil.baseStone(s) || b == calcite || b == dripstoneBlock;
    }

    private static Block calcite, dripstoneBlock;

    private static final EnumFacing[] LICHEN_DIRECTIONS = {EnumFacing.UP, EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST};

    private static final List<EnumFacing> SPREAD_ORDER = Arrays.asList(EnumFacing.values().clone());

    public static int lichen(World world, Random random, int x0, int z0) {
        return lichen(world, random, x0, z0, 104 + random.nextInt(157 - 104 + 1));
    }

    public static int lichen(World world, Random random, int x0, int z0, int count) {
        int placed = 0;
        for (int t = 0; t < count; t++) {
            int y = random.nextInt(256 + 64 + 1) - 64;
            int x = x0 + random.nextInt(16);
            int z = z0 + random.nextInt(16);
            if (y < 0 || y > 255 || y > oceanFloor(world, x, z) - 13) {
                continue;
            }
            if (lichenFeature(world, random, new BlockPos(x, y, z))) {
                placed++;
            }
        }
        return placed;
    }

    private static boolean lichenFeature(World world, Random random, BlockPos origin) {
        if (!lichenSpace(world.getBlockState(origin))) {
            return false;
        }
        List<EnumFacing> list = shuffledDirections(random, null);
        if (placeLichenIfPossible(world, random, origin, list)) {
            return true;
        }
        for (EnumFacing d : list) {
            List<EnumFacing> list2 = shuffledDirections(random, d.getOpposite());
            // 1.18.2's search loop sets the same neighbor (origin + d) each of its 20 rounds, and a failed round
            // changes nothing and draws nothing, so the first round decides.
            BlockPos p = origin.offset(d);
            IBlockState s = world.getBlockState(p);
            if (!lichenSpace(s) && !(s.getBlock() instanceof BlockGlowLichen)) {
                continue;
            }
            if (placeLichenIfPossible(world, random, p, list2)) {
                return true;
            }
        }
        return false;
    }

    private static List<EnumFacing> shuffledDirections(Random random, EnumFacing except) {
        List<EnumFacing> list = new ArrayList<EnumFacing>(5);
        for (EnumFacing d : LICHEN_DIRECTIONS) {
            if (d != except) {
                list.add(d);
            }
        }
        Collections.shuffle(list, random);
        return list;
    }

    private static boolean lichenSpace(IBlockState s) {
        return s.getBlock() == Blocks.AIR || s.getMaterial() == Material.WATER && s.getBlock() instanceof net.minecraft.block.BlockLiquid;
    }

    private static boolean placeLichenIfPossible(World world, Random random, BlockPos pos, List<EnumFacing> dirs) {
        for (EnumFacing d : dirs) {
            if (lichenBase(world.getBlockState(pos.offset(d)))) {
                // MultifaceBlock.getStateForPlacement: null (so nothing) if that face is taken or not full.
                IBlockState state = world.getBlockState(pos);
                int mask = BlockGlowLichen.faces(state);
                if (BlockGlowLichen.has(mask, d) || !BlockGlowLichen.supported(world, pos, d)) {
                    return false;
                }
                Waterlogging.placeKeepingWater(world, pos, BlockGlowLichen.of(mask | 1 << d.getIndex()), 2);
                if (random.nextFloat() < 0.5F) {
                    spreadFromFaceTowardRandomDirection(world, random, pos, d);
                }
                return true;
            }
        }
        return false;
    }

    private static boolean spreadFromFaceTowardRandomDirection(World world, Random random, BlockPos pos, EnumFacing face) {
        int mask = BlockGlowLichen.faces(world.getBlockState(pos));
        Collections.shuffle(SPREAD_ORDER, random);
        for (EnumFacing d : SPREAD_ORDER) {
            if (spreadFromFaceTowardDirection(world, pos, mask, face, d)) {
                return true;
            }
        }
        return false;
    }

    private static boolean spreadFromFaceTowardDirection(World world, BlockPos pos, int mask, EnumFacing face, EnumFacing d) {
        if (d.getAxis() == face.getAxis() || !BlockGlowLichen.has(mask, face) || BlockGlowLichen.has(mask, d)) {
            return false;
        }
        if (BlockGlowLichen.canAdd(world, pos, d)) {
            return spreadToFace(world, pos, d);
        }
        BlockPos side = pos.offset(d);
        if (BlockGlowLichen.canAdd(world, side, face)) {
            return spreadToFace(world, side, face);
        }
        BlockPos corner = side.offset(face);
        return BlockGlowLichen.canAdd(world, corner, d.getOpposite()) && spreadToFace(world, corner, d.getOpposite());
    }

    private static boolean spreadToFace(World world, BlockPos pos, EnumFacing face) {
        return Waterlogging.placeKeepingWater(world, pos, BlockGlowLichen.of(BlockGlowLichen.faces(world.getBlockState(pos)) | 1 << face.getIndex()), 2);
    }
}
