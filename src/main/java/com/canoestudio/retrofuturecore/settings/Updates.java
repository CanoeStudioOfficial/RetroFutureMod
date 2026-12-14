package com.canoestudio.retrofuturecore.settings;

import net.minecraftforge.common.ForgeVersion;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.versioning.ComparableVersion;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class Updates {

    private Updates() {
    }

    @Nullable
    public static String newer(String modid) {
        Family.Member m = Family.get(modid);
        ModContainer mod = Loader.instance().getIndexedModList().get(modid);
        if (m == null || mod == null) {
            return null;
        }
        ForgeVersion.CheckResult r = ForgeVersion.getResult(mod);
        if (r != null) {
            switch (r.status) {
                case OUTDATED:
                case BETA_OUTDATED:
                    return r.target != null ? r.target.toString() : null;
                case UP_TO_DATE:
                case AHEAD:
                case BETA:
                    return null;
                default:
                    break; // PENDING or FAILED: Core's own table
            }
        }
        return newer(mod.getVersion(), m.latest);
    }

    @Nullable
    public static String newer(String installed, String latest) {
        if (latest == null || latest.isEmpty() || installed == null || installed.isEmpty()) {
            return null;
        }
        return new ComparableVersion(latest).compareTo(new ComparableVersion(installed)) > 0 ? latest : null;
    }

    public static List<Family.Member> outdated() {
        List<Family.Member> list = new ArrayList<Family.Member>();
        for (Family.Member m : Family.MEMBERS) {
            if (newer(m.modid) != null) {
                list.add(m);
            }
        }
        return list;
    }
}
