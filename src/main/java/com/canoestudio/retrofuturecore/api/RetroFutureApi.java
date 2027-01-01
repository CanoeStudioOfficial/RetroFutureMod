package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.RetroFutureCore;

/**
 * RetroFuture's public API: the one place other mods call when they use a feature of these backports or register
 * content of their own. Everything public lives in this package and its subpackages ({@code api.bee},
 * {@code api.trial}).
 *
 * <p>One facade per backport, each forwarding to that module's own code:
 * <ul>
 *   <li>{@link CoreApi} - loot tables (modern JSON and 1.12.2), smithing upgrades.</li>
 *   <li>{@link BuzzyBeesApi} - bee flowers, bee nests, hive smoke.</li>
 *   <li>{@link CavesAndCliffsApi} - extended world height (y -64 to 319).</li>
 *   <li>{@link GameDropsApi} - axe stripping rules.</li>
 *   <li>{@link NetherUpdateApi} - Nether biomes and their fog.</li>
 *   <li>{@link WildUpdateApi} - goat horns, sculk replaceability.</li>
 *   <li>{@link TrailsAndTalesApi} - signs, note block heads, wolf armor, wolf and camel spawns.</li>
 *   <li>{@link TrickyTrialsApi} - trial chambers, spears.</li>
 *   <li>{@link UpdateAquaticApi} - the trident and its enchantments.</li>
 *   <li>{@link VillageAndPillageApi} - gossip, villager trade tiers, wandering trader trades.</li>
 * </ul>
 *
 * <p>Cross-module entry points:
 * <ul>
 *   <li>{@link SpearItem} - use the built-in spears or register a spear of your own; registering one also registers
 *       its client models ({@code <name>.json} and {@code <name>_in_hand.json}).</li>
 *   <li>{@link TridentItem}, {@link MaceItem}, {@link CrossbowItem} - the other weapons: the built-in item and
 *       {@code register(...)} for your own, which also registers its client model(s).</li>
 *   <li>{@link BundleItem}, {@link SpyglassItem}, {@link InstrumentItem}, {@link BrushItem}, {@link WindChargeItem}, {@link AnimalArmorItem} -
 *       the other items with their own model handling: the built-in item and {@code register(...)} for your own,
 *       which also registers its client model(s).</li>
 *   <li>{@link RecordItem}, {@link OminousBottleItem}, {@link HarnessItem}, {@link NautilusArmorItem},
 *       {@link IceBallItem} - discs, ominous bottles, happy ghast harnesses, nautilus armors and ice balls, each with
 *       {@code register(...)} and its client model.</li>
 *   <li>{@link CompassItem}, {@link RecoveryCompassItem}, {@link OnAStickItem} - compasses and the
 *       strider stick, each with {@code register(...)} and its client model or needle property.</li>
 *   <li>{@link GlowItemFrameItem}, {@link PotterySherdItem}, {@link SmithingTemplateItem}, {@link PiglinHeadItem}, {@link DecoratedPotItem},
 *       {@link CopperGolemStatueItem}, {@link CopperChestItem} - the remaining items: glow item frames, pottery sherds, armor
 *       trim templates and the block-backed piglin heads, decorated pots, copper golem statues and copper chests.</li>
 *   <li>{@link ModernContent} - register content ported from newer Minecraft versions (blocks, items, models,
 *       sounds) through one set of helpers.</li>
 * </ul>
 *
 * <p>See {@code CODEPATH.md} section P15 for the files this package owns and the sync rules that keep it intact.
 */
public final class RetroFutureApi {

    /** Mod ids of the ten backports. */
    public static final String CORE = "retrofuturecore";
    public static final String BUZZY_BEES = "retrofuturebuzzybees";
    public static final String CAVES_AND_CLIFFS = "retrofuturelushcave";
    public static final String GAME_DROPS = "retrofuturegamedrops";
    public static final String NETHER_UPDATE = "retrofuturenetherupdate";
    public static final String WILD_UPDATE = "retrofuturethewildupdate";
    public static final String TRAILS_AND_TALES = "retrofuturetrailsandtales";
    public static final String TRICKY_TRIALS = "retrofuturetrickytrials";
    public static final String UPDATE_AQUATIC = "retrofutureupdateaquatic";
    public static final String VILLAGE_AND_PILLAGE = "retrofuturevillageandpillage";

    private RetroFutureApi() {
    }

    /** @return Core's version, e.g. {@code 1.9.5} */
    public static String version() {
        return RetroFutureCore.VERSION;
    }
}
