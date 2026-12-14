package com.canoestudio.retrofuturevillageandpillage.trade;

import javax.annotation.Nullable;

public enum GossipType {

    MAJOR_NEGATIVE("major_negative", -5, 100, 10, 10),
    MINOR_NEGATIVE("minor_negative", -1, 200, 20, 20),
    // Capped at 25, the amount one cure gives, for the same reason as MAJOR_POSITIVE below.
    MINOR_POSITIVE("minor_positive", 1, 25, 1, 5),
    // Capped at 20, the amount one cure gives, so curing the same villager again adds nothing. It
    // was 100 in 1.14, which let a villager be cured over and over for an ever bigger discount.
    MAJOR_POSITIVE("major_positive", 5, 20, 0, 100),
    TRADING("trading", 1, 25, 2, 20);

    public final String id;

    public final int weight;

    public final int max;

    public final int decay;

    public final int shareFloor;

    GossipType(String id, int weight, int max, int decay, int shareFloor) {
        this.id = id;
        this.weight = weight;
        this.max = max;
        this.decay = decay;
        this.shareFloor = shareFloor;
    }

    @Nullable
    public static GossipType byId(String id) {
        for (GossipType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return null;
    }
}
