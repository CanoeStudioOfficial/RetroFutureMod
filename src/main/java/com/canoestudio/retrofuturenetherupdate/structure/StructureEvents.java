package com.canoestudio.retrofuturenetherupdate.structure;

import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturenetherupdate.common.Triggers;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class StructureEvents {

    static final List<String> FIRED = Collections.synchronizedList(new ArrayList<String>());

    public StructureEvents() {
    }

    public static List<String> firedForTest() {
        synchronized (FIRED) {
            return new ArrayList<String>(FIRED);
        }
    }

    static void init() {
        if (StructureContent.bastions()) {
            MinecraftForge.EVENT_BUS.register(new StructureEvents());
        }
    }

    static void fire(EntityPlayer player, String event) {
        String key = player.getName() + " " + event;
        synchronized (FIRED) {
            FIRED.remove(key);
            FIRED.add(key);
            if (FIRED.size() > 64) {
                FIRED.remove(0);
            }
        }
        Triggers.fire(player, event);
    }

    public static boolean inBastion(net.minecraft.world.World world, BlockPos pos) {
        ScatteredStructure bastions = ScatteredStructure.of(world, Structures.BASTION_REMNANT);
        return bastions != null && bastions.isInsideStructure(pos);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP) || event.player.ticksExisted % 20 != 0
                || event.player.world.provider.getDimension() != -1) {
            return;
        }
        if (inBastion(event.player.world, new BlockPos(event.player))) {
            fire(event.player, "enter_bastion");
        }
    }
}
