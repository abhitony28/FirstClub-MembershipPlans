package com.firstclub.membership.enums;

public enum Tier {
    SILVER,
    GOLD,
    PLATINUM;

    public boolean isHigherThan(Tier other) {
        return this.ordinal() > other.ordinal();
    }

    public boolean isLowerThan(Tier other) {
        return this.ordinal() < other.ordinal();
    }
}
