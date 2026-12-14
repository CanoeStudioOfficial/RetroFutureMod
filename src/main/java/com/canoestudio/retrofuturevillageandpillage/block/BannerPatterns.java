package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;
import com.canoestudio.retrofuturecore.tweak.TweakList;
import com.canoestudio.retrofuturecore.tweak.TweakLoomPattern;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.item.ItemBannerPattern;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.tileentity.BannerPattern;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The order the loom presents banner patterns in, and where the free ones end.
 *
 * <h2>Why this is not just the enum</h2>
 * 1.14 addresses patterns by their position in {@link BannerPattern}, and the loom leans on that
 * ordering twice: the button a player clicks <em>is</em> the ordinal, and everything past a fixed
 * point in the list is a pattern that cannot be chosen freely. Both of those break if the ordering
 * is not the one the loom was written against.
 *
 * <p>1.12.2's enum is 1.14's with two differences: it has no globe, and the creeper sits in the
 * middle of the list rather than with the other special patterns at the end. 1.14 moved it precisely
 * so the split could be "the last five" - so this rebuilds that arrangement.
 *
 * <p>Which leaves the list identical to 1.14's in everything the loom shows: the same thirty-four
 * choices, in the same order, four to a row and nine rows deep, so the scrollbar behaves the same
 * way too. The globe never appears in the free list, in 1.14 or here: it is added to 1.12.2's enum
 * by {@link com.canoestudio.retrofuturevillageandpillage.flora.GlobePattern} and joins the special patterns,
 * reached only through its pattern item, which the master cartographer sells.
 *
 * <h2>Index zero</h2>
 * {@code BASE} occupies it, as in 1.14, and doubles as "nothing chosen" - which is what makes zero a
 * usable empty value over the wire without a separate sentinel.
 */
public final class BannerPatterns {

    /** Nothing chosen. {@code BASE}'s own position, which no loom button ever selects. */
    public static final int NONE = 0;

    /** How many patterns one banner may carry. 1.14's limit, and 1.12.2's crafting limit too. */
    public static final int MAX_PATTERNS = 6;

    /**
     * The patterns a pattern item is needed for, in 1.14's order.
     *
     * <p>Listed rather than derived: {@link BannerPattern#hasPatternItem()} looks like the right
     * question and is not, because curly border and bricks answer yes to it and are both freely
     * chosen at a loom. That is 1.12.2 describing how the pattern was <em>crafted</em>, which 1.14
     * stopped using.
     */
    private static final BannerPattern[] SPECIAL = {
            BannerPattern.CREEPER,
            BannerPattern.SKULL,
            BannerPattern.FLOWER,
            BannerPattern.MOJANG,
    };

    /** BASE, the free patterns, then the special ones; rebuilt when a script changes the loom. */
    private static BannerPattern[] order;
    /** For each special pattern, by position: what pattern item it needs. */
    private static Ingredient[] items;
    private static int freeCount;
    private static int builtAt = -1;

    /** The last index a player may pick from the list. Everything above it needs a pattern item. */
    public static int freeCount() {
        build();
        return freeCount;
    }

    /**
     * The loom's own list (1.14's, with any other mod's patterns among the free ones), run through the scripts'
     * changes ({@code mods.retrofuture.Loom}). A pattern listed twice keeps its last entry.
     */
    private static synchronized void build() {
        TweakList<TweakLoomPattern> tweaks = RecipeTweaks.LOOM_PATTERNS;
        if (builtAt == tweaks.changes() && order != null) {
            return;
        }
        List<BannerPattern> special = new ArrayList<BannerPattern>();

        // The Globe, when there is one, leads the special patterns as in 1.14's enum. Asking for it
        // here is what guarantees it is in the enum before this list is built - see GlobePattern.
        BannerPattern globe = com.canoestudio.retrofuturevillageandpillage.flora.GlobePattern.globe();
        if (globe != null) {
            special.add(globe);
        }
        special.addAll(Arrays.asList(SPECIAL));

        List<TweakLoomPattern> own = new ArrayList<TweakLoomPattern>();
        for (BannerPattern pattern : BannerPattern.values()) {
            if (pattern != BannerPattern.BASE && !special.contains(pattern)) {
                own.add(entry(pattern, null));
            }
        }
        for (BannerPattern pattern : special) {
            own.add(entry(pattern, new PatternItem(pattern)));
        }

        Map<BannerPattern, Ingredient> chosen = new LinkedHashMap<BannerPattern, Ingredient>();
        for (TweakLoomPattern entry : tweaks.apply(own)) {
            BannerPattern pattern = byName(entry.pattern);
            if (pattern == null || pattern == BannerPattern.BASE) {
                RetroFutureVillageAndPillage.LOGGER.warn("mods.retrofuture.Loom: no banner pattern named {}.", entry.pattern);
                continue;
            }
            chosen.remove(pattern);
            chosen.put(pattern, entry.item);
        }

        List<BannerPattern> list = new ArrayList<BannerPattern>();
        List<Ingredient> needs = new ArrayList<Ingredient>();
        list.add(BannerPattern.BASE);
        needs.add(null);
        for (Map.Entry<BannerPattern, Ingredient> e : chosen.entrySet()) {
            if (e.getValue() == null) {
                list.add(e.getKey());
                needs.add(null);
            }
        }
        freeCount = list.size() - 1;
        for (Map.Entry<BannerPattern, Ingredient> e : chosen.entrySet()) {
            if (e.getValue() != null) {
                list.add(e.getKey());
                needs.add(e.getValue());
            }
        }
        order = list.toArray(new BannerPattern[list.size()]);
        items = needs.toArray(new Ingredient[needs.size()]);
        builtAt = tweaks.changes();
    }

    private static TweakLoomPattern entry(BannerPattern pattern, @Nullable Ingredient item) {
        return new TweakLoomPattern(pattern.name(), pattern.getHashname(), item);
    }

    @Nullable
    private static BannerPattern byName(String name) {
        for (BannerPattern pattern : BannerPattern.values()) {
            if (pattern.name().equalsIgnoreCase(name) || pattern.getHashname().equalsIgnoreCase(name)) {
                return pattern;
            }
        }
        return null;
    }

    /** A pattern item of this mod's for one pattern. */
    private static final class PatternItem extends Ingredient {

        private final BannerPattern pattern;

        PatternItem(BannerPattern pattern) {
            super(0);
            this.pattern = pattern;
        }

        @Override
        public boolean apply(@Nullable ItemStack stack) {
            return stack != null && stack.getItem() instanceof ItemBannerPattern
                    && ((ItemBannerPattern) stack.getItem()).getPattern() == this.pattern;
        }

        @Override
        public boolean isSimple() {
            return false;
        }
    }

    private BannerPatterns() {
    }

    /** @return how many positions there are, {@code BASE} included */
    public static int count() {
        build();
        return order.length;
    }

    /** @return the pattern at a position, or {@code BASE} for anything out of range */
    public static BannerPattern byIndex(int index) {
        build();
        return index >= 0 && index < order.length ? order[index] : BannerPattern.BASE;
    }

    /** @return where a pattern sits, or {@link #NONE} if it is not one this mod knows */
    public static int indexOf(BannerPattern pattern) {
        build();
        for (int i = 0; i < order.length; i++) {
            if (order[i] == pattern) {
                return i;
            }
        }

        return NONE;
    }

    /** @return true if this is one of the patterns the loom offers without a pattern item */
    public static boolean isFree(int index) {
        return index > NONE && index <= freeCount();
    }

    /** @return where the pattern this item unlocks sits, or {@link #NONE} if it unlocks none */
    public static int indexOfItem(ItemStack stack) {
        build();
        if (stack.isEmpty()) {
            return NONE;
        }
        for (int i = freeCount + 1; i < order.length; i++) {
            if (items[i] != null && items[i].apply(stack)) {
                return i;
            }
        }
        return NONE;
    }

    /** For {@code /backporttweaks loom}: each pattern in the loom's order, and what it needs. */
    public static List<String> probe() {
        build();
        List<String> out = new ArrayList<String>();
        for (int i = 1; i < order.length; i++) {
            Ingredient item = items[i];
            String needs = item == null ? "free" : item instanceof PatternItem ? "its banner pattern item" : "an item: "
                    + (item.getMatchingStacks().length == 0 ? "?" : item.getMatchingStacks()[0].getItem().getRegistryName());
            out.add(i + " " + order[i].name().toLowerCase(java.util.Locale.ROOT) + " (" + order[i].getHashname() + "): " + needs);
        }
        return out;
    }

    /** @return true if this item goes in the loom's pattern slot */
    public static boolean isPatternItem(ItemStack stack) {
        return indexOfItem(stack) != NONE;
    }
}
