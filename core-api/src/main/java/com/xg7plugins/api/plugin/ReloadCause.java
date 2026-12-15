package com.xg7plugins.api.plugin;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

/**
 * Represents the cause of a reload action within a plugin.
 * <p>
 * This class provides predefined reload causes as well as the ability to register custom causes.
 */
@Getter
@AllArgsConstructor
public class ReloadCause {

    //Custom causes registered by plugins
    private static final HashMap<String, List<ReloadCause>> customCauses = new HashMap<>();

    //Predefined reload causes
    public static final ReloadCause ALL = new ReloadCause("all");
    public static final ReloadCause DATABASE = new ReloadCause("database");
    public static final ReloadCause CONFIG = new ReloadCause("config");
    public static final ReloadCause EVENTS = new ReloadCause("events");
    public static final ReloadCause COMMANDS = new ReloadCause("commands");
    public static final ReloadCause TASKS = new ReloadCause("tasks");
    public static final ReloadCause MODULES = new ReloadCause("modules");
    public static final ReloadCause EXTENSIONS = new ReloadCause("extensions");

    private final String name;

    public boolean equals(String cause) {
        return name.equalsIgnoreCase("ALL") || name.equalsIgnoreCase(cause);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        ReloadCause that = (ReloadCause) o;
        return equals(that.getName());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(name);
    }

    /**
     * Registers a custom reload cause for a specific plugin.
     *
     * @param plugin The plugin registering the custom cause
     * @param cause The custom reload cause to register
     */
    public static void registerCause(Plugin plugin, ReloadCause cause) {
        customCauses.putIfAbsent(plugin.name(), new ArrayList<>());
        customCauses.get(plugin.name()).add(cause);
    }

    /**
     * Checks if a custom reload cause with the specified name exists for the given plugin.
     * @param plugin The plugin to check for the custom cause
     * @param name The name of the custom reload cause
     * @return True if the custom cause exists, false otherwise
     */
    public static boolean containsCause(Plugin plugin, String name) {
        return customCauses.containsKey(plugin.name()) && customCauses.get(plugin.name()).stream().anyMatch(cause -> cause.getName().toUpperCase().equals(name.toUpperCase()));
    }

    /**
     * Retrieves all custom reload causes registered for a specific plugin.
     * @param plugin The plugin to retrieve custom causes for
     * @return A list of custom reload causes for the plugin, or null if none exist
     */
    public static List<ReloadCause> getCausesOf(Plugin plugin) {
        return customCauses.get(plugin.name());
    }

    /**
     * Retrieves a reload cause by name for a specific plugin.
     * This includes both predefined and custom causes.
     *
     * @param plugin The plugin to retrieve the cause for
     * @param name The name of the reload cause
     * @return The corresponding ReloadCause instance, or null if not found
     */
    public static ReloadCause of(Plugin plugin, String name) {
        switch (name.toUpperCase()) {
            case "ALL":
                return ReloadCause.ALL;
            case "DATABASE":
                return ReloadCause.DATABASE;
            case "CONFIG":
                return ReloadCause.CONFIG;
            case "EVENTS":
                return ReloadCause.EVENTS;
            case "TASKS":
                return ReloadCause.TASKS;
            case "COMMANDS":
                return ReloadCause.COMMANDS;
            case "EXTENSIONS":
                return ReloadCause.EXTENSIONS;
            case "MODULES":
                return ReloadCause.MODULES;
            default:
                List<ReloadCause> custom = customCauses.get(plugin.name());
                if (custom == null) return null;
                return custom.stream().filter(cause -> cause.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
        }
    }
}

