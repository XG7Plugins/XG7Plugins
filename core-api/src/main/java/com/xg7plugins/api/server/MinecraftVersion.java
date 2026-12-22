package com.xg7plugins.api.server;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

@Getter
@EqualsAndHashCode
public final class MinecraftVersion implements Comparable<MinecraftVersion> {

    public static final Map<String, Integer> PROTOCOL_MAP = new HashMap<>();

    static {
        PROTOCOL_MAP.put("1.7.2", 4);
        PROTOCOL_MAP.put("1.7.5", 4);
        PROTOCOL_MAP.put("1.7.10", 5);

        PROTOCOL_MAP.put("1.8", 47);
        PROTOCOL_MAP.put("1.8.1", 47);
        PROTOCOL_MAP.put("1.8.2", 47);
        PROTOCOL_MAP.put("1.8.3", 47);
        PROTOCOL_MAP.put("1.8.4", 47);
        PROTOCOL_MAP.put("1.8.5", 47);
        PROTOCOL_MAP.put("1.8.6", 47);
        PROTOCOL_MAP.put("1.8.7", 47);
        PROTOCOL_MAP.put("1.8.8", 47);

        PROTOCOL_MAP.put("1.9", 107);
        PROTOCOL_MAP.put("1.9.1", 108);
        PROTOCOL_MAP.put("1.9.2", 109);
        PROTOCOL_MAP.put("1.9.4", 110);

        PROTOCOL_MAP.put("1.10", 210);
        PROTOCOL_MAP.put("1.10.2", 210);

        PROTOCOL_MAP.put("1.11", 315);
        PROTOCOL_MAP.put("1.11.1", 316);
        PROTOCOL_MAP.put("1.11.2", 316);

        PROTOCOL_MAP.put("1.12", 335);
        PROTOCOL_MAP.put("1.12.1", 338);
        PROTOCOL_MAP.put("1.12.2", 340);

        PROTOCOL_MAP.put("1.13", 393);
        PROTOCOL_MAP.put("1.13.1", 401);
        PROTOCOL_MAP.put("1.13.2", 404);
    }

    public static final int PROTOCOL_1_8 = 47;
    public static final int PROTOCOL_1_9 = 107;
    public static final int PROTOCOL_1_12_2 = 340;
    public static final int PROTOCOL_1_13 = 393;
    public static final int PROTOCOL_1_14 = 477;
    public static final int PROTOCOL_1_16_5 = 754;
    public static final int PROTOCOL_1_17 = 755;
    public static final int PROTOCOL_1_20_3 = 765;
    public static final int PROTOCOL_1_20_5 = 766;
    public static final int PROTOCOL_1_21 = 767;
    public static final int PROTOCOL_1_21_6 = 771;

    private final String raw;
    private final int protocol;

    public MinecraftVersion(String raw, int protocol) {
        this.raw = raw != null ? raw : "unknown";
        this.protocol = protocol;
    }

    public static MinecraftVersion of(String raw, int protocol) {
        return new MinecraftVersion(raw, protocol);
    }

    public boolean isAtLeast(int minProtocol) {
        return this.protocol >= minProtocol;
    }

    public boolean isNewerThan(int minProtocol) {
        return this.protocol > minProtocol;
    }

    public boolean isOlderThan(int maxProtocol) {
        return this.protocol < maxProtocol;
    }

    public boolean isBetween(int minProtocol, int maxProtocol) {
        return this.protocol >= minProtocol && this.protocol <= maxProtocol;
    }

    @Override
    public int compareTo(MinecraftVersion other) {
        return Integer.compare(this.protocol, other.protocol);
    }
    @Override
    public String toString() {
        return raw + " (protocol " + protocol + ")";
    }
}