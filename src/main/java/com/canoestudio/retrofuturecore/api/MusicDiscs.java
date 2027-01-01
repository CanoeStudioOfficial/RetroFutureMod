package com.canoestudio.retrofuturecore.api;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @deprecated renamed to {@link RecordItem} to follow the high-version vanilla class name; these static methods
 * forward there so old calls compile.
 */
@Deprecated
public final class MusicDiscs {

    private MusicDiscs() {
    }

    public static MusicDiscItem register(RegistryEvent.Register<Item> event, ResourceLocation id, SoundEvent song,
                                         int comparatorSignal) {
        return RecordItem.register(event, id, song, comparatorSignal);
    }

    public static MusicDiscItem register(RegistryEvent.Register<Item> event, ResourceLocation id, SoundEvent song,
                                         int comparatorSignal, @Nullable EnumRarity rarity) {
        return RecordItem.register(event, id, song, comparatorSignal, rarity);
    }

    public static Map<ResourceLocation, MusicDiscItem> all() {
        return new LinkedHashMap<ResourceLocation, MusicDiscItem>(RecordItem.all());
    }

    public static boolean isMusicDisc(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof MusicDiscItem;
    }
}
