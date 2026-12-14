package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.entity.passive.EntityVillager;

public final class JobSiteWork {

    private JobSiteWork() {
    }

    public static boolean canRestock(EntityVillager villager) {
        if (!ModConfig.jobs.enabled || !ModConfig.jobs.requireJobSite) {
            return true;
        }

        // No workstation defined for this career - ungated. See the note above on failing open.
        if (!JobSiteRegistry.hasSite(villager)) {
            return true;
        }

        // Has a workstation type but no reachable one claimed. Also ungated, deliberately: a village
        // that has not been given the right blocks should trade worse, not stop working entirely.
        if (JobSite.validated(villager) == null) {
            return !ModConfig.jobs.strictJobSite;
        }

        return JobSite.isAtSite(villager);
    }
}
