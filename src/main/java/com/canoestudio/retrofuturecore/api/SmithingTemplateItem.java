package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturetrailsandtales.smithing.ItemSmithingTemplate;

import com.canoestudio.retrofuturetrailsandtales.smithing.Templates;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturecore.smithing.ArmorTrims;
import com.canoestudio.retrofuturetrickytrials.decor.ItemTrimTemplate;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.oredict.OreDictionary;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Armor trim smithing templates for other mods: the built-in Flow and Bolt and all of Trails &amp; Tales', and trim
 * templates of your own.
 *
 * <p>A template registered with {@link #register} is a complete item and trim pattern: the item
 * {@code <namespace>:<path>_armor_trim_smithing_template} (registry name, translation key, uncommon rarity, the
 * "Smithing Template" tooltip using {@code trim_pattern.<namespace>.<path>} and
 * {@code item.<namespace>.smithing_template.*}), the {@code armorTrimTemplate} ore dictionary entry, and the trim
 * pattern {@code <namespace>:<path>} in Core's {@link ArmorTrims} (the smithing table recipe, the worn and item
 * overlays and the armor tooltip). Textures go at
 * {@code assets/<namespace>/textures/trims/models/armor/<path>[_leggings].png}; the item model is registered through
 * {@link ModernContent#model}: ship {@code assets/<namespace>/models/item/<path>_armor_trim_smithing_template.json}.
 * Register from your {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 */
public class SmithingTemplateItem {

    /** Pattern id -> its template item. */
    private static final Map<ResourceLocation, ItemTrimTemplate> CUSTOM = new LinkedHashMap<ResourceLocation, ItemTrimTemplate>();

    SmithingTemplateItem() {
    }

    /** Registers a trim template and its pattern, not drawn with a depth offset (as no 1.20 pattern is). */
    public static ItemTrimTemplate register(RegistryEvent.Register<Item> event, ResourceLocation patternId) {
        return register(event, patternId, false);
    }

    /**
     * Registers a trim template and its pattern.
     *
     * @param event     your {@code RegistryEvent.Register<Item>}
     * @param patternId the pattern's id, e.g. {@code mymod:ruby}; its item is {@code mymod:ruby_armor_trim_smithing_template}
     * @param decal     1.20's decal flag (drawn with a depth offset)
     * @return the template item registered
     * @throws IllegalArgumentException if that pattern was already registered here
     */
    public static ItemTrimTemplate register(RegistryEvent.Register<Item> event, ResourceLocation patternId, boolean decal) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(patternId)) {
                throw new IllegalArgumentException("A trim pattern is already registered under the name " + patternId);
            }
            final ResourceLocation itemId = new ResourceLocation(patternId.getNamespace(), patternId.getPath() + "_armor_trim_smithing_template");
            final ItemTrimTemplate template = new ItemTrimTemplate(patternId.getNamespace(), patternId.getPath());
            template.setRegistryName(itemId);
            template.setTranslationKey(itemId.getNamespace() + "." + itemId.getPath());
            CreativePlacement.place(template);
            event.getRegistry().register(template);
            ModernContent.model(template, 0, itemId);
            OreDictionary.registerOre("armorTrimTemplate", template);
            ArmorTrims.registerPattern(patternId, () -> template, patternId, decal);
            CUSTOM.put(patternId, template);
            return template;
        }
    }

    /** @return every trim template registered through {@link #register}, by pattern id, unmodifiable */
    public static Map<ResourceLocation, ItemTrimTemplate> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemTrimTemplate>(CUSTOM));
        }
    }

    /** @return true for any trim template item created through this API */
    public static boolean isTrimTemplate(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemTrimTemplate;
    }

    /**
     * @param template one of Trails & Tales' built-in smithing templates, e.g. netherite upgrade
     * @return its item, or null when the module is off
     */
    public static Item builtIn(Templates template) {
        return template == null ? null : template.item();
    }

    /** @return true for any built-in smithing template or custom trim template */
    public static boolean isTemplate(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (stack.getItem() instanceof ItemTrimTemplate || stack.getItem() instanceof ItemSmithingTemplate);
    }
}
