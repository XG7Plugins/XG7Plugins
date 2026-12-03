package com.xg7plugins.api.event;

public enum EventPriority {

    LOWEST,
    LOW,
    NORMAL,
    HIGH,
    HIGHEST,
    MONITOR;

    public static EventPriority fromString(String name) {
        for (EventPriority priority : values()) {
            if (priority.name().equalsIgnoreCase(name)) {
                return priority;
            }
        }
        throw new IllegalArgumentException("Invalid event priority: " + name);
    }

    public static EventPriority fromEnum(Enum<?> enumValue) {
        return fromString(enumValue.name());
    }

    public <E extends Enum<E>> E toEnum(Class<E> enumClass) {
        return Enum.valueOf(enumClass, name());
    }

}