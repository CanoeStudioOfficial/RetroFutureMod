package com.canoestudio.retrofuturecore.shared.campfire;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.creative.CreativePlacement;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class CampfireContent {

    public static final ResourceLocation ID = new ResourceLocation(RetroFutureCore.MOD_ID, "campfire");

    public static final String[] OLD_MODS = {"retrofuturevillageandpillage", "retrofuturebuzzybees"};

    @Nullable
    public static BlockCampfire campfire;

    @Nullable
    public static SoundEvent crackle;

    private static boolean active = true;

    private static final Map<String, Settings> SETTINGS = new LinkedHashMap<String, Settings>();
    @Nullable
    private static Consumer<EntityPlayer> cookStat;

    private static SimpleNetworkWrapper channel;

    private CampfireContent() {
    }

    public static void setActive(boolean registering) {
        active = registering;
    }

    public static boolean active() {
        return active;
    }

    // ---- settings other mods keep

    private static final class Settings {
        final IntSupplier cookTime;
        final Supplier<String[]> extraFoods;
        final Supplier<String[]> excludedFoods;

        Settings(IntSupplier cookTime, Supplier<String[]> extraFoods, Supplier<String[]> excludedFoods) {
            this.cookTime = cookTime;
            this.extraFoods = extraFoods;
            this.excludedFoods = excludedFoods;
        }
    }

    public static synchronized void settings(String modId, IntSupplier cookTime, Supplier<String[]> extraFoods,
                                             Supplier<String[]> excludedFoods) {
        SETTINGS.put(modId, new Settings(cookTime, extraFoods, excludedFoods));
    }

    @Nullable
    private static synchronized Settings current() {
        Settings vp = SETTINGS.get("retrofuturevillageandpillage");
        if (vp != null) {
            return vp;
        }
        return SETTINGS.isEmpty() ? null : SETTINGS.values().iterator().next();
    }

    public static int cookTime() {
        Settings s = current();
        return s == null ? 600 : s.cookTime.getAsInt();
    }

    static String[] extraFoods() {
        Settings s = current();
        return s == null ? new String[0] : s.extraFoods.get();
    }

    static String[] excludedFoods() {
        Settings s = current();
        return s == null ? new String[0] : s.excludedFoods.get();
    }

    public static void cookStat(Consumer<EntityPlayer> award) {
        cookStat = award;
    }

    static void awardCookStat(EntityPlayer player) {
        if (cookStat != null) {
            cookStat.accept(player);
        }
    }

    // ---- network: the dowsing burst

    public static void initNetwork() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel("retrofuturecore_fire");
        channel.registerMessage(PacketCampfireDowse.Handler.class, PacketCampfireDowse.class, 0, Side.CLIENT);
    }

    @Nullable
    static SimpleNetworkWrapper channel() {
        return channel;
    }

    // ---- registration

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        if (!active) {
            return;
        }
        campfire = new BlockCampfire();
        campfire.setRegistryName(ID);
        campfire.setTranslationKey(RetroFutureCore.MOD_ID + ".campfire");
        CreativePlacement.place(campfire);
        event.getRegistry().register(campfire);

        GameRegistry.registerTileEntity(TileEntityCampfire.class, ID);
        for (String mod : OLD_MODS) {
            Class<? extends TileEntityCampfire> legacy = mod.equals("retrofuturevillageandpillage") ? LegacyVillagerBackport.class
                    : LegacyBuzzyBees.class;
            GameRegistry.registerTileEntity(legacy, new ResourceLocation(mod, "campfire"));
        }
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (campfire == null) {
            return;
        }
        ItemBlock item = new ItemBlock(campfire);
        item.setRegistryName(campfire.getRegistryName());
        event.getRegistry().register(item);
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<net.minecraft.item.crafting.IRecipe> event) {
        if (campfire == null) {
            return;
        }
        event.getRegistry().register(new net.minecraftforge.oredict.ShapedOreRecipe(ID, new net.minecraft.item.ItemStack(campfire),
                " S ", "SCS", "LLL", 'S', "stickWood", 'L', "logWood",
                'C', new net.minecraft.item.ItemStack(net.minecraft.init.Items.COAL, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE))
                .setRegistryName(ID));
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (!active) {
            return;
        }
        ResourceLocation id = new ResourceLocation(RetroFutureCore.MOD_ID, "block.campfire.crackle");
        crackle = new SoundEvent(id).setRegistryName(id);
        event.getRegistry().register(crackle);
    }

    public static class Legacy extends TileEntityCampfire {
        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound compound) {
            NBTTagCompound out = super.writeToNBT(compound);
            out.setString("id", ID.toString());
            return out;
        }
    }

    public static final class LegacyVillagerBackport extends Legacy {
    }

    public static final class LegacyBuzzyBees extends Legacy {
    }
}
