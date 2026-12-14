package com.canoestudio.retrofuturecore.mechanics;

import net.minecraft.entity.Entity;

public interface AgeLockable {

    String LOCKED = "AgeLocked";

    boolean isBaby();

    int getAge();

    void setAge(int age);

    int startAge();

    static boolean isLocked(Entity entity) {
        return entity.getEntityData().getBoolean(LOCKED);
    }
}
