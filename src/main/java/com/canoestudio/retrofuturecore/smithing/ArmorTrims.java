package com.canoestudio.retrofuturecore.smithing;

import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class ArmorTrims {

    public static final String TAG = "Trim";
    public static final String PATTERN = "pattern";
    public static final String MATERIAL = "material";

    public static final int HIDE_UPGRADES = 128;

    public static final class Pattern {

        public final ResourceLocation id;
        public final ResourceLocation assetId;
        private final Supplier<Item> template;
        public final boolean decal;
        volatile boolean removed;

        Pattern(ResourceLocation id, Supplier<Item> template, ResourceLocation assetId, boolean decal) {
            this.id = id;
            this.template = template;
            this.assetId = assetId;
            this.decal = decal;
        }

        @Nullable
        public Item template() {
            return this.template.get();
        }

        public String translationKey() {
            return "trim_pattern." + this.id.getNamespace() + "." + this.id.getPath();
        }

        public ResourceLocation texture(boolean leggings) {
            return new ResourceLocation(this.assetId.getNamespace(),
                    "textures/trims/models/armor/" + this.assetId.getPath() + (leggings ? "_leggings" : "") + ".png");
        }
    }

    public static final class Material {

        public final ResourceLocation id;
        private final Predicate<ItemStack> ingredient;
        private final Supplier<List<ItemStack>> examples;
        public final ResourceLocation palette;
        public final int color;
        private final List<Predicate<ItemStack>> darkerOn = new ArrayList<Predicate<ItemStack>>();
        private final List<ResourceLocation> darkerPalettes = new ArrayList<ResourceLocation>();

        Material(ResourceLocation id, Predicate<ItemStack> ingredient, Supplier<List<ItemStack>> examples,
                 ResourceLocation palette, int color) {
            this.id = id;
            this.ingredient = ingredient;
            this.examples = examples;
            this.palette = palette;
            this.color = color;
        }

        public Material darkerOn(Predicate<ItemStack> armor, ResourceLocation palette) {
            synchronized (ArmorTrims.class) {
                this.darkerOn.add(armor);
                this.darkerPalettes.add(palette);
                PALETTES.put(palette.toString(), palette);
            }
            return this;
        }

        public boolean matches(ItemStack stack) {
            return !stack.isEmpty() && this.ingredient.test(stack);
        }

        public List<ItemStack> examples() {
            return this.examples.get();
        }

        public String translationKey() {
            return "trim_material." + this.id.getNamespace() + "." + this.id.getPath();
        }

        public ResourceLocation paletteFor(ItemStack armor) {
            for (int i = 0; i < this.darkerOn.size(); i++) {
                if (this.darkerOn.get(i).test(armor)) {
                    return this.darkerPalettes.get(i);
                }
            }
            return this.palette;
        }
    }

    public static final class Trim {

        public final Pattern pattern;
        public final Material material;

        Trim(Pattern pattern, Material material) {
            this.pattern = pattern;
            this.material = material;
        }
    }

    private static final Map<String, Pattern> PATTERNS = new LinkedHashMap<String, Pattern>();
    private static final Map<String, Material> MATERIALS = new LinkedHashMap<String, Material>();
    private static final Map<String, ResourceLocation> PALETTES = new LinkedHashMap<String, ResourceLocation>();
    private static final List<Predicate<ItemStack>> UNTRIMMABLE = new ArrayList<Predicate<ItemStack>>();
    private static final List<Predicate<Item>> ICONS = new ArrayList<Predicate<Item>>();

    private ArmorTrims() {
    }

    // ---------------------------------------------------------------------------------------------
    // Registration
    // ---------------------------------------------------------------------------------------------

    public static synchronized Pattern registerPattern(ResourceLocation id, Supplier<Item> template,
                                                       ResourceLocation assetId, boolean decal) {
        Pattern pattern = new Pattern(id, template, assetId, decal);
        PATTERNS.put(id.toString(), pattern);
        tweaksFrom(id.getNamespace());
        SmithingTemplates.addTrim(new TemplateIngredient(pattern), ArmorTrims::isTrimmable,
                (Predicate<ItemStack>) s -> material(s) != null, ArmorTrims::applyFromTable, id.getNamespace());
        return pattern;
    }

    public static synchronized Material registerMaterial(ResourceLocation id, Predicate<ItemStack> ingredient,
                                                         Supplier<List<ItemStack>> examples, ResourceLocation palette,
                                                         int color) {
        Material material = new Material(id, ingredient, examples, palette, color);
        MATERIALS.put(id.toString(), material);
        PALETTES.put(palette.toString(), palette);
        tweaksFrom(id.getNamespace());
        return material;
    }

    public static synchronized boolean removePattern(ResourceLocation id) {
        Pattern pattern = PATTERNS.remove(id.toString());
        if (pattern == null) {
            return false;
        }
        pattern.removed = true;
        return true;
    }

    public static synchronized boolean removeMaterial(ResourceLocation id) {
        return MATERIALS.remove(id.toString()) != null;
    }

    private static void tweaksFrom(String modid) {
        if (!net.minecraftforge.fml.common.Loader.isModLoaded(modid)) {
            return; // a script's own id
        }
        com.canoestudio.retrofuturecore.tweak.RecipeTweaks.register(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.ARMOR_TRIMS,
                modid, args -> probe());
    }

    private static List<String> probe() {
        List<String> out = new ArrayList<String>();
        for (Pattern p : patterns()) {
            Item template = p.template();
            out.add("pattern " + p.id + " <- " + (template == null ? "?" : template.getRegistryName()));
        }
        for (Material m : materials()) {
            List<ItemStack> examples = m.examples();
            out.add("material " + m.id + " <- " + (examples.isEmpty() ? "?" : examples.get(0).getItem().getRegistryName())
                    + ", palette " + m.palette);
        }
        return out;
    }

    public static synchronized void excludeArmor(Predicate<ItemStack> armor) {
        UNTRIMMABLE.add(armor);
    }

    public static synchronized void drawOnIcon(Predicate<Item> items) {
        ICONS.add(items);
    }

    public static synchronized boolean drawsOnIcon(Item item) {
        if (!(item instanceof ItemArmor) || item.getRegistryName() == null) {
            return false;
        }
        ResourceLocation name = item.getRegistryName();
        if ("minecraft".equals(name.getNamespace()) || name.getPath().contains("netherite")) {
            return true;
        }
        for (Predicate<Item> p : ICONS) {
            if (p.test(item)) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------------------------------------
    // Lookup
    // ---------------------------------------------------------------------------------------------

    public static synchronized Collection<Pattern> patterns() {
        return Collections.unmodifiableCollection(new ArrayList<Pattern>(PATTERNS.values()));
    }

    public static synchronized Collection<Material> materials() {
        return Collections.unmodifiableCollection(new ArrayList<Material>(MATERIALS.values()));
    }

    public static synchronized Collection<ResourceLocation> palettes() {
        return Collections.unmodifiableCollection(new ArrayList<ResourceLocation>(PALETTES.values()));
    }

    @Nullable
    public static synchronized Pattern pattern(ResourceLocation id) {
        return PATTERNS.get(id.toString());
    }

    @Nullable
    public static synchronized Material material(ResourceLocation id) {
        return MATERIALS.get(id.toString());
    }

    @Nullable
    public static synchronized Pattern patternForTemplate(ItemStack template) {
        if (template.isEmpty()) {
            return null;
        }
        for (Pattern p : PATTERNS.values()) {
            if (p.template() == template.getItem()) {
                return p;
            }
        }
        return null;
    }

    @Nullable
    public static synchronized Material material(ItemStack addition) {
        for (Material m : MATERIALS.values()) {
            if (m.matches(addition)) {
                return m;
            }
        }
        return null;
    }

    public enum ModdedArmor {
        OFF, CHECKED, ALL
    }

    @Nullable
    private static Supplier<ModdedArmor> moddedArmorSetting;

    public static synchronized void moddedArmorSetting(Supplier<ModdedArmor> setting) {
        moddedArmorSetting = setting;
    }

    public static ModdedArmor moddedArmor() {
        Supplier<ModdedArmor> s = moddedArmorSetting;
        ModdedArmor m = null;
        if (s != null) {
            try {
                m = s.get();
            } catch (RuntimeException e) {
                m = null;
            }
        }
        return m == null ? ModdedArmor.CHECKED : m;
    }

    private static java.util.Set<String> untrimmable;

    private static synchronized java.util.Set<String> untrimmable() {
        if (untrimmable == null) {
            java.util.Set<String> out = new java.util.HashSet<String>();
            try (java.io.InputStream in = ArmorTrims.class.getResourceAsStream("/assets/retrofuturecore/armor_trim_icons.json")) {
                if (in != null) {
                    com.google.gson.JsonObject root = new com.google.gson.JsonParser()
                            .parse(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                    for (java.util.Map.Entry<String, com.google.gson.JsonElement> e : root.entrySet()) {
                        if (e.getValue().isJsonPrimitive() && "untrimmable".equals(e.getValue().getAsString())) {
                            out.add(e.getKey());
                        }
                    }
                }
            } catch (Exception e) {
                com.canoestudio.retrofuturecore.RetroFutureCore.LOGGER.warn("Armor trims: cannot read the untrimmable list", e);
            }
            untrimmable = out;
        }
        return untrimmable;
    }

    public static synchronized boolean isTrimmable(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemArmor)) {
            return false;
        }
        ItemArmor armor = (ItemArmor) stack.getItem();
        if (armor.getRegistryName() != null && untrimmable().contains(armor.getRegistryName().toString())) {
            // Hats, crowns, glasses and the like from other mods, listed by eye (armor_trim_icons.json).
            return false;
        }
        if (armor.damageReduceAmount <= 0 && armor.toughness <= 0.0F) {
            // Wearables that are no armor (hats, crowns, glasses, a lifebelt): 1.20's trimmable_armor lists armor only.
            return false;
        }
        for (Predicate<ItemStack> p : UNTRIMMABLE) {
            if (p.test(stack)) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    public static Trim get(ItemStack stack) {
        NBTTagCompound tag = stack.isEmpty() ? null : stack.getTagCompound();
        if (tag == null || !tag.hasKey(TAG, Constants.NBT.TAG_COMPOUND) || !isTrimmable(stack)) {
            return null;
        }
        NBTTagCompound trim = tag.getCompoundTag(TAG);
        Pattern pattern;
        Material material;
        synchronized (ArmorTrims.class) {
            pattern = PATTERNS.get(trim.getString(PATTERN));
            material = MATERIALS.get(trim.getString(MATERIAL));
        }
        return pattern == null || material == null ? null : new Trim(pattern, material);
    }

    public static ItemStack apply(ItemStack armor, Pattern pattern, Material material) {
        ItemStack out = armor.copy();
        out.setCount(1);
        NBTTagCompound trim = new NBTTagCompound();
        trim.setString(PATTERN, pattern.id.toString());
        trim.setString(MATERIAL, material.id.toString());
        if (!out.hasTagCompound()) {
            out.setTagCompound(new NBTTagCompound());
        }
        out.getTagCompound().setTag(TAG, trim);
        return out;
    }

    static ItemStack applyFromTable(ItemStack template, ItemStack base, ItemStack addition) {
        Pattern pattern = patternForTemplate(template);
        Material material = material(addition);
        if (pattern == null || material == null || !isTrimmable(base)) {
            return ItemStack.EMPTY;
        }
        Trim now = get(base);
        if (now != null && now.pattern == pattern && now.material == material) {
            return ItemStack.EMPTY;
        }
        return apply(base, pattern, material);
    }

    public static boolean showsInTooltip(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null || !tag.hasKey("HideFlags", Constants.NBT.TAG_ANY_NUMERIC)
                || (tag.getInteger("HideFlags") & HIDE_UPGRADES) == 0;
    }

    private static final class TemplateIngredient extends Ingredient {

        private final Pattern pattern;

        TemplateIngredient(Pattern pattern) {
            super(0);
            this.pattern = pattern;
        }

        @Override
        public boolean apply(@Nullable ItemStack stack) {
            return stack != null && !stack.isEmpty() && !this.pattern.removed && this.pattern.template() == stack.getItem();
        }

        @Override
        public ItemStack[] getMatchingStacks() {
            Item item = this.pattern.removed ? null : this.pattern.template();
            return item == null ? new ItemStack[0] : new ItemStack[] {new ItemStack(item)};
        }

        @Override
        public boolean isSimple() {
            return false;
        }
    }
}
