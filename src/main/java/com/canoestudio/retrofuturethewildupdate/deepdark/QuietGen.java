package com.canoestudio.retrofuturethewildupdate.deepdark;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.BlockSnapshot;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class QuietGen {

    private QuietGen() {
    }

    public static void run(World world, Runnable body) {
        boolean was = world.captureBlockSnapshots;
        List<BlockSnapshot> captured = world.capturedBlockSnapshots;
        int before = captured.size();
        world.captureBlockSnapshots = true;
        Map<BlockPos, IBlockState> changed = new LinkedHashMap<BlockPos, IBlockState>();
        try {
            body.run();
        } finally {
            world.captureBlockSnapshots = was;
            for (int i = before; i < captured.size(); i++) {
                BlockSnapshot s = captured.get(i);
                if ((s.getFlag() & 2) != 0 && !changed.containsKey(s.getPos())) {
                    changed.put(s.getPos(), s.getReplacedBlock());
                }
            }
            while (captured.size() > before) {
                captured.remove(captured.size() - 1);
            }
        }
        if (world.isRemote) {
            return;
        }
        for (Map.Entry<BlockPos, IBlockState> e : changed.entrySet()) {
            BlockPos pos = e.getKey();
            if (!world.isBlockLoaded(pos)) {
                continue;
            }
            Chunk chunk = world.getChunk(pos);
            if (chunk.isPopulated()) {
                world.notifyBlockUpdate(pos, e.getValue(), world.getBlockState(pos), 3);
            }
        }
    }
}
