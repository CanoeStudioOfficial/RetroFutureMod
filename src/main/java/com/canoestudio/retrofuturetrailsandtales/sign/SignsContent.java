package com.canoestudio.retrofuturetrailsandtales.sign;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.Content;
import com.canoestudio.retrofuturetrailsandtales.common.Owners;

import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class SignsContent {

    private static final List<SoundEvent> SOUNDS = new ArrayList<SoundEvent>();
    public static final SoundEvent WAXED_INTERACT_FAIL = event("block.sign.waxed_interact_fail");
    public static final SoundEvent DYE_USE = event("item.dye.use");
    public static final SoundEvent GLOW_INK_SAC_USE = event("item.glow_ink_sac.use");
    public static final SoundEvent INK_SAC_USE = event("item.ink_sac.use");
    public static final SoundEvent HONEYCOMB_WAX_ON = event("item.honeycomb.wax_on");

    @Nullable
    public static Item honeycomb;
    @Nullable
    public static Item glowInkSac;
    public static boolean modernDyes;

    private SignsContent() {
    }

    private static SoundEvent event(String name) {
        SoundEvent e = new SoundEvent(Content.id(name));
        e.setRegistryName(Content.id(name));
        SOUNDS.add(e);
        return e;
    }

    public static boolean enabled() {
        return ModConfig.signs.enabled;
    }

    public static void preInit() {
        if (enabled()) {
            SignData.register();
            MinecraftForge.EVENT_BUS.register(SignInteraction.class);
        }
    }

    public static void init() {
        if (enabled()) {
            honeycomb = Owners.theirs(Owners.BUZZY_BEES, "honeycomb");
            glowInkSac = Owners.theirs(Owners.CAVES_AND_CLIFFS, "glow_ink_sac");
            modernDyes = Owners.theirs(Owners.VILLAGE_AND_PILLAGE, "black_dye") != null;
        }
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<TileEntity> event) {
        if (enabled() && event.getObject() instanceof TileEntitySign) {
            event.addCapability(SignData.KEY, new SignData.Provider((TileEntitySign) event.getObject()));
        }
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (enabled()) {
            for (SoundEvent e : SOUNDS) {
                event.getRegistry().register(e);
            }
        }
    }
}
