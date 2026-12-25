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
            new Member("retrofuturecore", "", "retrofuture-series", "minecraft:beacon", 0xFFFFFF, 1788299, "1.9.1"),
            new Member("retrofutureupdateaquatic", "1.13", "update-aquatic-backport", "retrofutureupdateaquatic:tube_coral_block", 0xFFFFFF, 1788248, "1.6.1"),
            new Member("retrofuturevillageandpillage", "1.14", "village-and-pillage-backport", "retrofuturevillageandpillage:barrel", 0xFFFFFF, 1671232, "2.11.0"),
            new Member("retrofuturebuzzybees", "1.15", "buzzy-bees-backport", "retrofuturebuzzybees:honeycomb_block", 0xFFFFFF, 1788311, "1.4.3"),
            new Member("retrofuturenetherupdate", "1.16", "nether-update-backport", "retrofuturenetherupdate:ancient_debris", 0xFFFFFF, 1790727, "1.5.1"),
            new Member("retrofuturelushcave", "1.17", "caves-and-cliffs-backport", "retrofuturelushcave:amethyst_block", 0xFFFFFF, 1788326, "1.5.1"),
            new Member("retrofuturethewildupdate", "1.19", "wild-update-backport", "retrofuturethewildupdate:sculk", 0xFFFFFF, 1788320, "1.4.3"),
            new Member("retrofuturetrailsandtales", "1.20", "trails-and-tales-backport", "retrofuturetrailsandtales:cherry_log", 0xFFFFFF, 1788323, "1.3.0"),
            new Member("retrofuturetrickytrials", "1.21", "tricky-trials-backport", "retrofuturetrickytrials:crafter", 0xFFFFFF, 1790743, "1.4.1"),
            new Member("retrofuturegamedrops", "26.1", "game-drops-backport", "retrofuturegamedrops:sulfur", 0xFFFFFF, 1813758, "1.4.0")));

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
