package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturetrickytrials.decor.DecorContent;

import net.minecraftforge.fml.common.registry.ForgeRegistries;

import net.minecraft.item.ItemRecord;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Minecraft 1.19+'s {@code RecordItem}: a music disc on 1.12.2's record item, carrying its own comparator signal for
 * the vanilla jukebox and Core's jukebox patch (P41), with the API to make discs of your own.
 *
 * <p>A disc registered with {@link #register} is a complete item: 1.12.2's record behaviour (jukebox, "Now Playing",
 * tooltip, record stat), its comparator signal ({@link #comparatorSignal()}, read by name by {@code JukeboxSignal}),
 * its song ({@link #music()}), and - on the client - its item model through {@link ModernContent#model}: ship
 * {@code assets/<namespace>/models/item/<path>.json}. The song is the sound event you pass - make it with
 * {@link ModernContent#sound} so it is registered in the sound registry event and define it in your
 * {@code sounds.json}; give every disc its own sound event. The description line ("Now Playing" and the tooltip) is
 * {@code item.record.<path>.desc}; the item name is {@code <modid>.<path>}. Register from your
 * {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 */
public class RecordItem extends MusicDiscItem {

    /** Registration order. */
    private static final Map<ResourceLocation, RecordItem> CUSTOM = new LinkedHashMap<ResourceLocation, RecordItem>();

    public RecordItem(String recordName, SoundEvent music, int comparatorSignal, @Nullable EnumRarity rarity) {
        super(recordName, music, comparatorSignal, rarity);
    }

    /**
     * Registers a music disc, rare as vanilla's records.
     *
     * @param event            your {@code RegistryEvent.Register<Item>}
     * @param id               the disc's registry name, e.g. {@code mymod:ruby_disc}
     * @param song             the sound event the jukebox plays (registered by {@link ModernContent#sound})
     * @param comparatorSignal the comparator output while playing, 0 to 15 (clamped)
     * @return the disc registered
     * @throws IllegalArgumentException if a disc is already registered under this name
     */
    public static RecordItem register(RegistryEvent.Register<Item> event, ResourceLocation id, SoundEvent song,
                                      int comparatorSignal) {
        return register(event, id, song, comparatorSignal, null);
    }

    /**
     * Registers a music disc with a rarity of your own.
     *
     * @param rarity the name color, or null for vanilla records' rare
     * @see #register(RegistryEvent.Register, ResourceLocation, SoundEvent, int)
     */
    public static RecordItem register(RegistryEvent.Register<Item> event, ResourceLocation id, SoundEvent song,
                                      int comparatorSignal, @Nullable EnumRarity rarity) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A music disc is already registered under the name " + id);
            }
            RecordItem disc = new RecordItem(id.getPath(), song,
                    Math.max(0, Math.min(15, comparatorSignal)), rarity);
            disc.setRegistryName(id);
            disc.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(disc);
            event.getRegistry().register(disc);
            ModernContent.model(disc, 0, id);
            CUSTOM.put(id, disc);
            return disc;
        }
    }

    /** @return every disc registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, RecordItem> all() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, RecordItem>(CUSTOM));
        }
    }

    /** @return true for any disc registered through this API */
    public static boolean isRecord(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof RecordItem;
    }

    /**
     * @return every built-in RetroFuture music disc (module discs included), by registry name, unmodifiable
     */
    public static Map<String, ItemRecord> builtIn() {
        Map<String, ItemRecord> out = new LinkedHashMap<String, ItemRecord>();
        String[] ids = {
                "retrofuturelushcave:music_disc_otherside",
                "retrofuturenetherupdate:music_disc_pigstep",
                "retrofuturethewildupdate:music_disc_5",
                "retrofuturegamedrops:music_disc_bounce"
        };
        for (String name : ids) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(name));
            if (item instanceof ItemRecord) {
                out.put(name, (ItemRecord) item);
            }
        }
        for (ItemRecord disc : DecorContent.DISC_ITEMS.values()) {
            if (disc != null && disc.getRegistryName() != null) {
                out.put(disc.getRegistryName().toString(), disc);
            }
        }
        return Collections.unmodifiableMap(out);
    }
}
