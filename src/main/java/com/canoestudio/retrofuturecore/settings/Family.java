package com.canoestudio.retrofuturecore.settings;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class Family {

    public static final class Member {
        public final String modid;
        public final String version;
        public final String icon;
        public final int color;
        public final int curseForgeProject;
        public final String latest;

        Member(String modid, String version, String icon, int color, int curseForgeProject, String latest) {
            this.modid = modid;
            this.version = version;
            this.icon = icon;
            this.color = color;
            this.curseForgeProject = curseForgeProject;
            this.latest = latest;
        }

        public String nameKey() {
            return "retrofuturecore.settings.family." + this.modid;
        }

        public String aboutKey() {
            return "retrofuturecore.settings.family." + this.modid + ".about";
        }

        public String curseForgeUrl() {
            return "https://www.curseforge.com/projects/" + this.curseForgeProject;
        }
    }

    public static final List<Member> MEMBERS = Collections.unmodifiableList(Arrays.asList(
            new Member("retrofuturecore", "", "retrofuturecore", 0x6FE3E1, 1788299, "1.8.0"),
            new Member("retrofutureupdateaquatic", "1.13", "update-aquatic-backport", 0x4FC9B8, 1788248, "1.5.0"),
            new Member("retrofuturevillageandpillage", "1.14", "village-and-pillage-backport", 0xE8B04A, 1671232, "2.9.0"),
            new Member("retrofuturebuzzybees", "1.15", "buzzy-bees-backport", 0xF2C94C, 1788311, "1.4.0"),
            new Member("retrofuturenetherupdate", "1.16", "nether-update-backport", 0xE8703A, 1790727, "1.4.0"),
            new Member("retrofuturelushcave", "1.17", "caves-and-cliffs-backport", 0x4FC9B8, 1788326, "1.4.0"),
            new Member("retrofuturethewildupdate", "1.19", "wild-update-backport", 0x7CC85A, 1788320, "1.4.0"),
            new Member("retrofuturetrailsandtales", "1.20", "trails-and-tales-backport", 0xF29AC0, 1788323, "1.2.0"),
            new Member("retrofuturetrickytrials", "1.21", "tricky-trials-backport", 0xE08A4A, 1790743, "1.3.0"),
            new Member("retrofuturegamedrops", "26.1", "game-drops-backport", 0xE6E08A, 1813758, "1.3.0")));

    private Family() {
    }

    public static Member get(String modid) {
        for (Member m : MEMBERS) {
            if (m.modid.equals(modid)) {
                return m;
            }
        }
        return null;
    }
}
