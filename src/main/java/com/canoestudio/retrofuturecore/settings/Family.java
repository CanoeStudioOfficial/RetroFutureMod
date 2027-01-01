package com.canoestudio.retrofuturecore.settings;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The backport family, oldest update first, as the settings screen lists it. A member that is not installed is
 * still listed, dimmed, with a link to its CurseForge project.
 */
public final class Family {

    /** One mod of the family. */
    public static final class Member {
        public final String modid;
        /** The update's vanilla version, such as {@code 1.14}; empty for Core. */
        public final String version;
        /** Its icon, {@code textures/gui/family/<icon>.png} in Core's assets. */
        public final String icon;
        /** The block shown for it in the screens, as a registry id; empty for none. */
        public final String block;
        /** The page color: the glow of its family icon, as 0xRRGGBB. */
        public final int color;
        public final int curseForgeProject;
        /**
         * Its newest released version when this Core was built: the fallback when Forge's update check did not run
         * ({@link Updates}). Update it with every release of any family mod.
         */
        public final String latest;

        Member(String modid, String version, String icon, String block, int color, int curseForgeProject, String latest) {
            this.modid = modid;
            this.version = version;
            this.icon = icon;
            this.block = block;
            this.color = color;
            this.curseForgeProject = curseForgeProject;
            this.latest = latest;
        }

        /** @return the lang key of its short name ("Update Aquatic") */
        public String nameKey() {
            return "retrofuturecore.settings.family." + this.modid;
        }

        /** @return the lang key of its one-line summary, shown when it is not installed */
        public String aboutKey() {
            return "retrofuturecore.settings.family." + this.modid + ".about";
        }

        public String curseForgeUrl() {
            return "https://www.curseforge.com/projects/" + this.curseForgeProject;
        }
    }

    public static final List<Member> MEMBERS = Collections.unmodifiableList(Arrays.asList(
            new Member("retrofuturecore", "", "retrofuture-series", "minecraft:beacon", 0xFFFFFF, 1788299, "1.9.5"),
            new Member("update_aquatic", "1.13", "retrofuture-series", "retrofuturecore:tube_coral_block", 0xFFFFFF, 1788248, "1.6.3"),
            new Member("village_and_pillage", "1.14", "retrofuture-series", "retrofuturecore:barrel", 0xFFFFFF, 1671232, "2.11.2"),
            new Member("buzzy_bees", "1.15", "retrofuture-series", "retrofuturecore:honeycomb_block", 0xFFFFFF, 1788311, "1.4.3"),
            new Member("nether_update", "1.16", "retrofuture-series", "retrofuturecore:ancient_debris", 0xFFFFFF, 1790727, "1.5.2"),
            new Member("lush_caves", "1.17", "retrofuture-series", "retrofuturecore:amethyst_block", 0xFFFFFF, 1788326, "1.5.4"),
            new Member("wild_update", "1.19", "retrofuture-series", "retrofuturecore:sculk", 0xFFFFFF, 1788320, "1.4.4"),
            new Member("trails_and_tales", "1.20", "retrofuture-series", "retrofuturecore:cherry_log", 0xFFFFFF, 1788323, "1.3.1"),
            new Member("tricky_trials", "1.21", "retrofuture-series", "retrofuturecore:crafter", 0xFFFFFF, 1790743, "1.4.3"),
            new Member("game_drops", "26.1", "retrofuture-series", "retrofuturecore:sulfur", 0xFFFFFF, 1813758, "1.4.1")));

    private Family() {
    }

    /** @return the member with this modid, or null for a mod outside the family */
    public static Member get(String modid) {
        for (Member m : MEMBERS) {
            if (m.modid.equals(modid)) {
                return m;
            }
        }
        return null;
    }
}
