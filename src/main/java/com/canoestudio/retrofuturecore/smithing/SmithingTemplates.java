package com.canoestudio.retrofuturecore.smithing;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.NBTTagCompound;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

public final class SmithingTemplates {

    @FunctionalInterface
    public interface TrimApplier {
        ItemStack apply(ItemStack template, ItemStack base, ItemStack addition);
    }

    public static final class Result {

        private final ItemStack result;
        private final boolean consumesTemplate;

        Result(ItemStack result, boolean consumesTemplate) {
            this.result = result;
            this.consumesTemplate = consumesTemplate;
        }

        public ItemStack result() {
            return this.result.copy();
        }

        public boolean consumesTemplate() {
            return this.consumesTemplate;
        }
    }

    public static final class Recipe {

        public final List<ItemStack> templates;
        public final List<ItemStack> bases;
        public final List<ItemStack> additions;
        public final ItemStack example;
        public final boolean trim;
        public final String source;

        Recipe(List<ItemStack> templates, List<ItemStack> bases, List<ItemStack> additions, ItemStack example,
               boolean trim, String source) {
            this.templates = templates;
            this.bases = bases;
            this.additions = additions;
            this.example = example;
            this.trim = trim;
            this.source = source;
        }
    }

    private static final class Transform {
        final Ingredient template;
        final Ingredient base;
        final Ingredient addition;
        final ItemStack result;
        final String source;

        Transform(Ingredient template, Ingredient base, Ingredient addition, ItemStack result, String source) {
            this.template = template;
            this.base = base;
            this.addition = addition;
            this.result = result;
            this.source = source;
        }
    }

    private static final class Trim {
        final Ingredient template;
        final Predicate<ItemStack> base;
        final Predicate<ItemStack> addition;
        final TrimApplier applier;
        final String source;

        Trim(Ingredient template, Predicate<ItemStack> base, Predicate<ItemStack> addition, TrimApplier applier, String source) {
            this.template = template;
            this.base = base;
            this.addition = addition;
            this.applier = applier;
            this.source = source;
        }
    }

    private static final List<Transform> TRANSFORMS = new ArrayList<Transform>();
    private static final List<Trim> TRIMS = new ArrayList<Trim>();
    private static final Set<String> TABLES = new LinkedHashSet<String>();
    private static final Set<String> TEMPLATE_MODS = new LinkedHashSet<String>();

    @Nullable
    private static Ingredient upgradeTemplate;
    private static BooleanSupplier upgradeTemplateRequired = () -> false;

    private SmithingTemplates() {
    }

    // ---------------------------------------------------------------------------------------------
    // Registration
    // ---------------------------------------------------------------------------------------------

    public static synchronized void requireForUpgrades(String modId, Ingredient template, BooleanSupplier required) {
        upgradeTemplate = template;
        upgradeTemplateRequired = required;
        TEMPLATE_MODS.add(modId);
    }

    public static synchronized void addTransform(Ingredient template, Ingredient base, Ingredient addition,
                                                 ItemStack result, String source) {
        TRANSFORMS.add(new Transform(template, base, addition, result.copy(), source));
        TEMPLATE_MODS.add(source);
    }

    public static synchronized void addTrim(Ingredient template, Predicate<ItemStack> base, Ingredient addition,
                                            TrimApplier applier, String source) {
        addTrim(template, base, (Predicate<ItemStack>) addition::apply, applier, source);
    }

    public static synchronized void addTrim(Ingredient template, Predicate<ItemStack> base, Predicate<ItemStack> addition,
                                            TrimApplier applier, String source) {
        TRIMS.add(new Trim(template, base, addition, applier, source));
        TEMPLATE_MODS.add(source);
    }

    public static synchronized void declareTableSupport(String tableModId) {
        if (TABLES.add(tableModId)) {
            RetroFutureCore.LOGGER.info("Smithing table with a template slot: {}.", tableModId);
        }
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.SMITHING,
                tableModId, SmithingUpgrades::probe);
    }

    // ---------------------------------------------------------------------------------------------
    // What a table and a recipe viewer read
    // ---------------------------------------------------------------------------------------------

    public static synchronized boolean templateSlot() {
        return !TEMPLATE_MODS.isEmpty() && !TABLES.isEmpty();
    }

    public static synchronized Set<String> tables() {
        return Collections.unmodifiableSet(new LinkedHashSet<String>(TABLES));
    }

    public static synchronized boolean upgradesNeedTemplate() {
        return templateSlot() && upgradeTemplate != null && upgradeTemplateRequired.getAsBoolean();
    }

    public static synchronized boolean isTemplate(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (upgradeTemplate != null && upgradeTemplate.apply(stack)) {
            return true;
        }
        for (Transform t : TRANSFORMS) {
            if (t.template.apply(stack)) {
                return true;
            }
        }
        for (Trim t : TRIMS) {
            if (t.template.apply(stack)) {
                return true;
            }
        }
        return false;
    }

    public static synchronized boolean isBase(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (upgradeTemplate != null && SmithingUpgrades.isUpgradable(stack)) {
            return true;
        }
        for (Transform t : TRANSFORMS) {
            if (t.base.apply(stack)) {
                return true;
            }
        }
        for (Trim t : TRIMS) {
            if (t.base.test(stack)) {
                return true;
            }
        }
        return false;
    }

    public static synchronized boolean isAddition(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (upgradeTemplate != null && SmithingUpgrades.isIngot(stack)) {
            return true;
        }
        for (Transform t : TRANSFORMS) {
            if (t.addition.apply(stack)) {
                return true;
            }
        }
        for (Trim t : TRIMS) {
            if (t.addition.test(stack)) {
                return true;
            }
        }
        return false;
    }

    public static synchronized boolean isTrimTemplate(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (Trim t : TRIMS) {
            if (t.template.apply(stack)) {
                return true;
            }
        }
        return false;
    }

    public static synchronized boolean isUpgradeTemplate(ItemStack stack) {
        return !stack.isEmpty() && upgradeTemplate != null && upgradeTemplate.apply(stack);
    }

    @Nullable
    public static synchronized Result find(ItemStack template, ItemStack base, ItemStack addition) {
        if (base.isEmpty() || addition.isEmpty()) {
            return null;
        }
        if (!template.isEmpty()) {
            for (Transform t : TRANSFORMS) {
                if (t.template.apply(template) && t.base.apply(base) && t.addition.apply(addition)) {
                    return new Result(carryOver(base, t.result.copy()), true);
                }
            }
            for (Trim t : TRIMS) {
                if (t.template.apply(template) && t.base.test(base) && t.addition.test(addition)) {
                    ItemStack out = t.applier.apply(template, base, addition);
                    if (!out.isEmpty()) {
                        return new Result(out, true);
                    }
                }
            }
        }
        boolean withTemplate = upgradeTemplate != null && !template.isEmpty() && upgradeTemplate.apply(template);
        boolean withoutTemplate = template.isEmpty() && !upgradesNeedTemplate();
        if (withTemplate || withoutTemplate) {
            SmithingUpgrades.Upgrade upgrade = SmithingUpgrades.findAny(base, addition);
            if (upgrade != null) {
                return new Result(carryOver(base, upgrade.result()), withTemplate);
            }
        }
        return null;
    }

    public static ItemStack carryOver(ItemStack base, ItemStack out) {
        NBTTagCompound tag = base.getTagCompound();
        if (tag != null) {
            NBTTagCompound merged = out.hasTagCompound() ? out.getTagCompound().copy() : new NBTTagCompound();
            merged.merge(tag);
            out.setTagCompound(merged);
        }
        if (out.isItemStackDamageable() && base.isItemStackDamageable()) {
            out.setItemDamage(Math.min(base.getItemDamage(), out.getMaxDamage() - 1));
        }
        return out;
    }

    public static synchronized List<Recipe> list() {
        List<Recipe> list = new ArrayList<Recipe>();
        for (Transform t : TRANSFORMS) {
            List<ItemStack> bases = stacks(t.base);
            List<ItemStack> additions = stacks(t.addition);
            ItemStack example = bases.isEmpty() ? ItemStack.EMPTY : carryOver(bases.get(0), t.result.copy());
            list.add(new Recipe(stacks(t.template), bases, additions, example, false, t.source));
        }
        if (upgradeTemplate != null) {
            for (SmithingUpgrades.Upgrade u : SmithingUpgrades.listAny()) {
                List<ItemStack> additions = u.additions();
                list.add(new Recipe(stacks(upgradeTemplate), Collections.singletonList(new ItemStack(u.base)), additions,
                        u.result(), false, u.source));
            }
        }
        for (Trim t : TRIMS) {
            List<ItemStack> templates = stacks(t.template);
            list.add(new Recipe(templates, Collections.<ItemStack>emptyList(), Collections.<ItemStack>emptyList(),
                    ItemStack.EMPTY, true, t.source));
        }
        return list;
    }

    private static List<ItemStack> stacks(Ingredient ingredient) {
        List<ItemStack> out = new ArrayList<ItemStack>();
        for (ItemStack s : ingredient.getMatchingStacks()) {
            out.add(s.copy());
        }
        return out;
    }

    public static Ingredient of(Item... items) {
        return Ingredient.fromItems(items);
    }
}
