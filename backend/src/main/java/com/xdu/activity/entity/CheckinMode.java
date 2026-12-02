package com.xdu.activity.entity;

public enum CheckinMode {
    BASIC,
    DYNAMIC,
    GEO,
    BOTH;

    public boolean requiresDynamic() {
        return this == DYNAMIC || this == BOTH;
    }

    public boolean requiresGeo() {
        return this == GEO || this == BOTH;
    }
}
