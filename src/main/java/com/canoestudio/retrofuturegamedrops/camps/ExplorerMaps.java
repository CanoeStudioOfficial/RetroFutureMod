package com.canoestudio.retrofuturegamedrops.camps;

import com.canoestudio.retrofuturecore.locate.StructureClaims;
import com.canoestudio.retrofuturecore.locate.StructureLocate;
import com.canoestudio.retrofuturecore.map.MapIcons;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapData;
import net.minecraft.world.storage.MapDecoration;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ExplorerMaps {

    static final class Kind {
        final String item;
        final String icon;
        final int color;
        @Nullable
        final String legacyName;
        MapDecoration.Type type;
        Item registered;

        Kind(String item, String icon, int color, @Nullable String legacyName) {
            this.item = item;
            this.icon = icon;
            this.color = color;
            this.legacyName = legacyName;
        }
    }

    static final Map<String, Kind> KINDS = new LinkedHashMap<String, Kind>();

    static {
        add("abandoned_camp_map", "abandoned_camp", -1, null);
        add("buried_ancient_city_map", "ancient_city", -1, null);
        add("buried_mineshaft_map", "mineshaft", -1, null);
        add("buried_treasure_map", "red_x", -1, "filled_map.buried_treasure");
        add("buried_trial_chambers_map", "trial_chambers", MapIcons.TRIAL_CHAMBERS_COLOR, "filled_map.trial_chambers");
        add("desert_pyramid_map", "desert_pyramid", -1, null);
        add("desert_village_map", "desert_village", MapIcons.LIGHT_GRAY, "filled_map.village_desert");
        add("jungle_pyramid_map", "jungle_temple", MapIcons.LIGHT_GRAY, "filled_map.explorer_jungle");
        add("ocean_monument_map", "MONUMENT", 0, "filled_map.monument");
        add("plains_village_map", "plains_village", MapIcons.LIGHT_GRAY, "filled_map.village_plains");
        add("savanna_village_map", "savanna_village", MapIcons.LIGHT_GRAY, "filled_map.village_savanna");
        add("snowy_village_map", "snowy_village", MapIcons.LIGHT_GRAY, "filled_map.village_snowy");
        add("swamp_hut_map", "swamp_hut", MapIcons.LIGHT_GRAY, "filled_map.explorer_swamp");
        add("taiga_village_map", "taiga_village", MapIcons.LIGHT_GRAY, "filled_map.village_taiga");
        add("warm_ocean_ruins_map", "warm_ocean_ruins", -1, null);
        add("woodland_mansion_map", "MANSION", 0, "filled_map.mansion");
    }

    private static void add(String item, String icon, int color, @Nullable String legacyName) {
        KINDS.put(item, new Kind(item, icon, color, legacyName));
    }

    private ExplorerMaps() {
    }

    static void preInit() {
        for (Kind k : KINDS.values()) {
            k.type = k.icon.equals(k.icon.toUpperCase()) ? MapDecoration.Type.valueOf(k.icon) : MapIcons.get(k.icon, k.color);
        }
    }

    static List<Item> items() {
        List<Item> out = new ArrayList<Item>();
        for (Kind k : KINDS.values()) {
            if (k.registered == null) {
                k.registered = new ItemExplorerMap().setRegistryName(RetroFutureGameDrops.MOD_ID, k.item)
                        .setTranslationKey(RetroFutureGameDrops.MOD_ID + "." + k.item);
            }
            out.add(k.registered);
        }
        return out;
    }

    @Nullable
    static Kind kind(String item) {
        return KINDS.get(item.substring(item.indexOf(':') + 1));
    }

    @Nullable
    public static MapDecoration.Type type(String item) {
        Kind k = kind(item);
        return k == null ? null : k.type;
    }

    @Nullable
    public static ItemStack create(World world, BlockPos from, Item item, String destination, String decoration,
                                   int searchRadius, boolean skipExisting) {
        if (!(world instanceof WorldServer)) {
            return null;
        }
        StructureLocate.Found best = null;
        for (String id : CampSettings.structureTag(destination)) {
            StructureLocate.Found found = locate((WorldServer) world, from, id, searchRadius, skipExisting);
            if (found != null && (best == null || from.distanceSq(found.pos) < from.distanceSq(best.pos))) {
                best = found;
            }
        }
        if (best == null) {
            return null;
        }
        if (skipExisting && best.chunk != null) {
            StructureClaims.of(world).claim(best.id, best.chunk.x, best.chunk.z);
        }
        BlockPos target = best.pos;
        Kind kind = KINDS.get(item.getRegistryName().getPath());
        MapDecoration.Type type = byDecoration(decoration, kind == null ? null : kind.type);
        if (type == null) {
            return null;
        }
        ItemStack map = setupNewMap(world, item, target.getX(), target.getZ(), (byte) 2);
        ItemMap.renderBiomePreviewMap(world, map);
        MapData.addTargetDecoration(map, target, "+", type);
        return map;
    }

    @Nullable
    private static StructureLocate.Found locate(WorldServer world, BlockPos from, String id, int rings, boolean skipExisting) {
        CampSettings.Variant camp = CampSettings.get().variant(id);
        if (!StructureLocate.known(id) || camp != null && !AbandonedCampStructure.possible(camp)) {
            return null;
        }
        try {
            // Each member is searched without claiming; create claims the nearest of them.
            return StructureLocate.nearest(world, from, id, rings, skipExisting, false);
        } catch (StructureLocate.Unavailable e) {
            return null;
        } catch (RuntimeException e) {
            RetroFutureGameDrops.LOGGER.warn("Explorer map: locating {} failed.", id, e);
            return null;
        }
    }

    @Nullable
    private static MapDecoration.Type byDecoration(String decoration, @Nullable MapDecoration.Type fallback) {
        String d = decoration.substring(decoration.indexOf(':') + 1);
        switch (d) {
            case "mansion":
                return MapDecoration.Type.MANSION;
            case "monument":
                return MapDecoration.Type.MONUMENT;
            case "ocean_ruin_warm":
                return MapIcons.find("warm_ocean_ruins");
            default:
                MapDecoration.Type t = MapIcons.find(d);
                return t != null ? t : fallback;
        }
    }

    static ItemStack setupNewMap(World world, Item item, int x, int z, byte scale) {
        ItemStack stack = new ItemStack(item, 1, world.getUniqueDataId("map"));
        String name = "map_" + stack.getMetadata();
        MapData data = new MapData(name);
        world.setData(name, data);
        data.scale = scale;
        data.calculateMapCenter(x, z, data.scale);
        data.dimension = world.provider.getDimension();
        data.trackingPosition = true;
        data.unlimitedTracking = true;
        data.markDirty();
        return stack;
    }

    // ---- 26.3's ExplorerMapItemFix, live

    static ItemStack upgrade(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != Items.FILLED_MAP || !stack.hasTagCompound()
                || !stack.getTagCompound().hasKey("Decorations", 9)) {
            return stack;
        }
        NBTTagList list = stack.getTagCompound().getTagList("Decorations", 10);
        Kind kind = null;
        for (int i = 0; i < list.tagCount() && kind == null; i++) {
            NBTTagCompound d = list.getCompoundTagAt(i);
            if (!"+".equals(d.getString("id"))) {
                continue;
            }
            int ordinal = d.getByte("type") & 0xFF;
            MapDecoration.Type[] types = MapDecoration.Type.values();
            if (ordinal >= types.length) {
                continue;
            }
            for (Kind k : KINDS.values()) {
                if (k.legacyName != null && k.type == types[ordinal] && k.registered != null) {
                    kind = k;
                    break;
                }
            }
        }
        if (kind == null) {
            return stack;
        }
        ItemStack out = new ItemStack(kind.registered, stack.getCount(), stack.getMetadata());
        NBTTagCompound tag = stack.getTagCompound().copy();
        if (tag.hasKey("display", 10)) {
            NBTTagCompound display = tag.getCompoundTag("display");
            if (kind.legacyName.equals(display.getString("LocName"))) {
                display.removeTag("LocName");
            }
            if (display.isEmpty()) {
                tag.removeTag("display");
            }
        }
        out.setTagCompound(tag);
        return out;
    }

    static boolean upgrade(MerchantRecipeList recipes) {
        boolean changed = false;
        for (int i = 0; i < recipes.size(); i++) {
            MerchantRecipe r = recipes.get(i);
            ItemStack sold = r.getItemToSell();
            ItemStack upgraded = upgrade(sold);
            if (upgraded != sold) {
                NBTTagCompound tag = r.writeToTags();
                tag.setTag("sell", upgraded.writeToNBT(new NBTTagCompound()));
                recipes.set(i, new MerchantRecipe(tag));
                changed = true;
            }
        }
        return changed;
    }

    public static final class Events {
        @SubscribeEvent
        public void playerTick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP) || event.player.ticksExisted % 20 != 0) {
                return;
            }
            EntityPlayer p = event.player;
            for (int i = 0; i < p.inventory.getSizeInventory(); i++) {
                ItemStack s = p.inventory.getStackInSlot(i);
                ItemStack u = upgrade(s);
                if (u != s) {
                    p.inventory.setInventorySlotContents(i, u);
                }
            }
        }

        @SubscribeEvent
        public void open(PlayerContainerEvent.Open event) {
            Container c = event.getContainer();
            if (!(event.getEntityPlayer() instanceof EntityPlayerMP)) {
                return;
            }
            if (c instanceof ContainerMerchant) {
                IMerchant merchant = merchant((ContainerMerchant) c);
                MerchantRecipeList recipes = merchant == null ? null : merchant.getRecipes(event.getEntityPlayer());
                if (recipes != null) {
                    // In place: the list is the merchant's own, and the server sends it after this event. (IMerchant's
                    // setRecipes is client-only: calling it here kicked the player on a dedicated server.)
                    upgrade(recipes);
                }
                return;
            }
            for (Slot slot : c.inventorySlots) {
                ItemStack s = slot.getStack();
                ItemStack u = upgrade(s);
                if (u != s) {
                    slot.putStack(u);
                }
            }
            c.detectAndSendChanges();
        }
    }

    private static java.lang.reflect.Field merchantField;

    @Nullable
    static synchronized IMerchant merchant(ContainerMerchant c) {
        try {
            if (merchantField == null) {
                for (java.lang.reflect.Field f : ContainerMerchant.class.getDeclaredFields()) {
                    if (f.getType() == IMerchant.class) {
                        f.setAccessible(true);
                        merchantField = f;
                    }
                }
            }
            return merchantField == null ? null : (IMerchant) merchantField.get(c);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    public static List<String> names() {
        return Collections.unmodifiableList(new ArrayList<String>(KINDS.keySet()));
    }
}
