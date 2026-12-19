package com.xg7plugins.modules.config.file;

import com.xg7plugins.api.utils.StringCases;
import com.google.gson.Gson;
import com.xg7plugins.api.utils.time.Time;
import com.xg7plugins.api.utils.time.TimeParser;
import com.xg7plugins.modules.config.ConfigManager;
import com.xg7plugins.modules.config.ConfigModule;
import com.xg7plugins.modules.config.typeadapter.ConfigTypeAdapter;
import dev.dejvokep.boostedyaml.block.implementation.Section;
import dev.dejvokep.boostedyaml.route.Route;
import lombok.AccessLevel;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Configuration manager class that handles YAML configuration files.
 * Provides methods for loading, saving, and accessing configuration data
 * with automatic version control and backup functionality.
 */
@Getter
public class ConfigSection {

    private static final Gson GSON = new Gson();

    private final ConfigFile file;
    @Getter(AccessLevel.NONE)
    private final String currentPath;
    @Getter(AccessLevel.NONE)
    private final Section section;

    public ConfigSection(ConfigFile file, String path, Section root) {

        if (root == null) throw new NullPointerException("Root section is null!");

        this.file = file;
        this.currentPath = path == null ? "" : path;
        this.section = this.currentPath.isEmpty() ? root : root.getSection(this.currentPath, null);

    }

    /**
     * Gets a value from the configuration with type conversion.
     * Supports primitive types, enums, UUIDs, and custom type adapters.
     *
     * @param path              Path to the configuration value
     * @param type              The expected class type
     * @param defaultValue      Default value if not found or conversion fails
     * @param ignoreNonexistent Whether to ignore missing values
     * @param optionalTypeArgs  Optional arguments for type conversion
     * @param <T>               The expected return type
     * @return Value if present and convertible, otherwise defaultValue
     */
    @Nullable
    @SuppressWarnings("unchecked")
    public <T> T get(String path, Class<T> type, T defaultValue, boolean ignoreNonexistent, Object... optionalTypeArgs) {

        if (path.isEmpty()) {
            T value = getAs("", type, optionalTypeArgs);
            return value != null ? value : defaultValue;
        }

        if (verifyAbsent(path, ignoreNonexistent)) return defaultValue;

        Object object = getByPath(path);
        if (object == null) return defaultValue;

        if (type == Object.class || type == String.class || type == Map.class) {
            return (T) object;
        }

        if (isNumericType(type)) {
            try {
                Number number = object instanceof Number ? (Number) object : parseNumber(object.toString(), type);
                if (type == Integer.class || type == int.class) return (T) (Integer) number.intValue();
                if (type == Double.class || type == double.class) return (T) (Double) number.doubleValue();
                if (type == Long.class || type == long.class) return (T) (Long) number.longValue();
                if (type == Float.class || type == float.class) return (T) (Float) number.floatValue();
                if (type == Short.class || type == short.class) return (T) (Short) number.shortValue();
                if (type == Byte.class || type == byte.class) return (T) (Byte) number.byteValue();
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }

        if (List.class.isAssignableFrom(type)) {
            return (T) getList(path, Object.class).orElse(new ArrayList<>());
        }

        String objectAsString = object.toString();

        if (type.isEnum()) {
            try {
                @SuppressWarnings("unchecked")
                Class<? extends Enum<?>> enumClass = (Class<? extends Enum<?>>) type;
                return (T) Enum.valueOf((Class<? extends Enum>) enumClass, StringCases.toUpperCase(objectAsString));
            } catch (Exception e) {
                return defaultValue;
            }
        }

        if (type == UUID.class) {
            try {
                return (T) UUID.fromString(objectAsString);
            } catch (Exception e) {
                return defaultValue;
            }
        }

        if (type == Time.class) {
            return (T) getTime(path);
        }

        T value = getAs(path, type, optionalTypeArgs);

        return value != null ? value : defaultValue;
    }
    @SuppressWarnings("unchecked")
    public <T> T get(String path) {
        return (T) get(path, Object.class);
    }

    public <T> T get(String path, Class<T> type, Object... optionalTypeArgs) {
        return get(path, type, null, true, optionalTypeArgs);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String path, T defaultValue, Object... optionalTypeArgs) {
        return get(path, (Class<T>) defaultValue.getClass(), defaultValue, true, optionalTypeArgs);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String path, T defaultValue, boolean ignoreNonexistent, Object... optionalTypeArgs) {
        return get(path, (Class<T>) defaultValue.getClass(), defaultValue, ignoreNonexistent, optionalTypeArgs);
    }

    // ===================== GET OPTIONAL =====================

    @SuppressWarnings("unchecked")
    public <T> Optional<T> getOptional(String path) {
        return Optional.ofNullable((T) get(path));
    }

    public <T> Optional<T> getOptional(String path, Class<T> type, Object... optionalTypeArgs) {
        return getOptional(path, type, true, optionalTypeArgs);
    }

    public <T> Optional<T> getOptional(String path, Class<T> type, boolean ignoreNonexistent, Object... optionalTypeArgs) {
        return Optional.ofNullable(get(path, type, null, ignoreNonexistent, optionalTypeArgs));
    }

    private static boolean isNumericType(Class<?> type) {
        return type == Integer.class || type == int.class ||
                type == Double.class || type == double.class ||
                type == Long.class || type == long.class ||
                type == Float.class || type == float.class ||
                type == Short.class || type == short.class ||
                type == Byte.class || type == byte.class;
    }

    private static Number parseNumber(String value, Class<?> type) {
        String trimmed = value == null ? "" : value.trim();
        if (type == Double.class || type == double.class) return Double.parseDouble(trimmed);
        if (type == Long.class || type == long.class) return Long.parseLong(trimmed);
        if (type == Float.class || type == float.class) return Float.parseFloat(trimmed);
        if (type == Short.class || type == short.class) return Short.parseShort(trimmed);
        if (type == Byte.class || type == byte.class) return Byte.parseByte(trimmed);
        return Integer.parseInt(trimmed);
    }

    /**
     * Verifies if a configuration path exists and has a non-null value.
     * Optionally logs warnings if the path is missing or empty.
     *
     * @param path              Path to verify in the configuration
     * @param ignoreNonexistent Whether to suppress warning messages
     * @return true if the path exists and has value, false otherwise
     */
    private boolean verifyAbsent(String path, boolean ignoreNonexistent) {
        if (!contains(path)) {
            if (!ignoreNonexistent && file.getPlugin().getPluginLogger() != null) {
                file.getPlugin().getPluginLogger().warn("config", this.currentPath + path + " not found in " + file.getName() + ".yml");
            }
            return true;
        }
        if (getByPath(path) == null) {
            if (!ignoreNonexistent && file.getPlugin().getPluginLogger() != null) {
                file.getPlugin().getPluginLogger().warn("config", this.currentPath + path + " in " + file.getName() + " is empty");
            }
            return true;
        }
        return false;
    }

    private Object getByPath(String path) {
        if (section == null || path == null || path.isEmpty() || !exists()) return null;
        return normalize(section.get(path));
    }

    /**
     * Gets the type of the value associated with the given key in the configuration.
     *
     * @param key The key to check the type for
     * @return The Class representing the type of the value
     */
    public Class<?> getType(String key) {
        Object object = getByPath(key);
        if (object == null) return Object.class;

        String objectAsString = object.toString();

        if (TimeParser.isTime(objectAsString)) {
            return Time.class;
        }

        try {
            UUID.fromString(objectAsString);
            return UUID.class;
        } catch (Exception ignored) {
        }

        return object.getClass();
    }

    /**
     * Gets a value from the configuration with type conversion using a type adapter.
     *
     * @param path             Path to the configuration value
     * @param type             The expected class type
     * @param optionalTypeArgs Optional arguments for type conversion
     * @param <T>              The expected return type
     * @return The value at the specified path, converted to the expected type
     */
    @SuppressWarnings("unchecked")
    public <T> T getAs(String path, Class<T> type, Object... optionalTypeArgs) {
        ConfigTypeAdapter<T> adapter = (ConfigTypeAdapter<T>) getConfigManager().getAdapters().get(type);

        if (adapter != null) {
            return adapter.fromConfig(this, path, optionalTypeArgs);
        }

        Object raw = path.isEmpty() ? getData() : getByPath(path);
        if (raw == null) return null;

        if (type == Object.class) return (T) raw;
        if (type == String.class && raw instanceof String) return (T) raw;
        if (type == Map.class && raw instanceof Map) return (T) raw;
        if (type == Boolean.class || type == boolean.class) return (T) raw;

        return GSON.fromJson(GSON.toJson(raw), type);
    }

    private ConfigManager getConfigManager() {
        if (file.getConfigManager() != null) return file.getConfigManager();
        return ConfigModule.get().getConfigManager(file.getPlugin());
    }

    /**
     * Gets a list of values from the configuration with type conversion.
     * Supports primitive types and maps.
     *
     * @param path              Path to the configuration list
     * @param type              The expected element type class
     * @param ignoreNonexistent Whether to ignore missing values
     * @param <T>               The expected element type
     * @return Optional containing the list if present and convertible
     */
    @SuppressWarnings("unchecked")
    public <T> Optional<List<T>> getList(String path, Class<T> type, boolean ignoreNonexistent) {
        if (verifyAbsent(path, ignoreNonexistent)) return Optional.empty();

        Object raw = getByPath(path);
        if (!(raw instanceof List)) return Optional.empty();

        List<Object> list = (List<Object>) raw;

        if (
                type == Object.class || type == String.class || type == Integer.class || type == int.class ||
                        type == Boolean.class || type == boolean.class || type == Double.class || type == double.class ||
                        type == Long.class || type == long.class || type == Float.class || type == float.class ||
                        type == Short.class || type == short.class || type == Map.class
        ) {
            return Optional.of((List<T>) list);
        }

        if (type.isEnum()) {
            Class<? extends Enum<?>> enumClass = (Class<? extends Enum<?>>) type;

            List<String> enumValues = list.stream().map(Object::toString).collect(Collectors.toList());

            List<T> enumList = new ArrayList<>();

            for (String enumValue : enumValues) {
                T enumConstant = (T) Enum.valueOf((Class) enumClass, enumValue);
                enumList.add(enumConstant);
            }
            return Optional.of(enumList);
        }

        List<T> converted = new ArrayList<>();
        for (Object element : list) {
            converted.add(GSON.fromJson(GSON.toJson(element), type));
        }
        return Optional.of(converted);
    }

    public <T> Optional<List<T>> getList(String path, Class<T> type) {
        return getList(path, type, true);
    }

    /**
     * Gets the current path of this configuration section.
     *
     * @return The current path as a string
     */
    public String getPath() {
        return currentPath;
    }

    /**
     * @return the last path -> config.section -> section
     * @deprecated use #getPath() instead
     */
    @Deprecated
    public String getName() {
        String path = getPath();
        if (path.isEmpty()) return "";
        int lastDot = path.lastIndexOf(".");
        return lastDot == -1 ? path : path.substring(lastDot + 1);
    }

    /**
     * Gets a time duration value from the configuration.
     *
     * @param path              Path to the time value
     * @param defaultTime       The default time to return if the path does not exist
     * @param ignoreNonexistent Whether to ignore missing values
     * @return The time value at the specified path, or defaultTime if not found
     */
    @NotNull
    public Time getTimeOrDefault(String path, Time defaultTime, boolean ignoreNonexistent) {
        Object raw = getByPath(path);
        String time = raw == null ? null : raw.toString();
        if (time == null) {
            if (!ignoreNonexistent && file.getPlugin().getPluginLogger() != null) {
                file.getPlugin().getPluginLogger().warn("config", this.currentPath + path + " not found in " + file.getName() + ".yml");
            }
            return defaultTime;
        }
        long milliseconds;
        try {
            milliseconds = TimeParser.convertToMilliseconds(time);
        } catch (TimeParser.TimeParseException e) {
            throw new RuntimeException(e);
        }
        return milliseconds == 0 ? defaultTime : Time.of(milliseconds);
    }

    /**
     * Gets a time duration value from the configuration.
     *
     * @param path        Path to the time value
     * @param defaultTime The default time to return if the path does not exist
     * @return The time value at the specified path, or the default time if not found
     */
    @NotNull
    public Time getTimeOrDefault(String path, Time defaultTime) {
        return getTimeOrDefault(path, defaultTime, true);
    }

    /**
     * Gets a time duration value from the configuration.
     *
     * @param path Path to the time value
     * @return The time value at the specified path
     */
    @NotNull
    public Time getTime(String path) {
        return getTimeOrDefault(path, Time.of(0));
    }

    /**
     * Gets a time duration value from the configuration in milliseconds.
     *
     * @param path         The path to the time value
     * @param defaultValue The default value in milliseconds if the path does not exist
     * @return The time value at the specified path in milliseconds, or the default value if not found
     */
    public Long getTimeInMilliseconds(String path, Long defaultValue) {
        return getTimeOrDefault(path, Time.of(defaultValue)).toMilliseconds();
    }

    /**
     * Gets a time duration value from the configuration in milliseconds.
     *
     * @param path The path to the time value
     * @return The time value at the specified path in milliseconds
     */
    public Long getTimeInMilliseconds(String path) {
        return getTime(path).toMilliseconds();
    }

    /**
     * Sets a value in the configuration at the specified path.
     *
     * @param path  The path where the value should be set
     * @param value The value to set at the specified path
     */
    public void set(String path, Object value) {
        if (section != null) section.set(path, value);
    }

    /**
     * Removes a value from the configuration at the specified path.
     *
     * @param path The path of the value to remove
     */
    public void remove(String path) {
        if (section != null) section.remove(path);
    }

    /**
     * Gets all keys in the configuration section.
     *
     * @param deep Whether to include keys from nested sections
     * @return A set of all keys in the configuration section
     */
    public Set<String> getKeys(boolean deep) {
        if (!exists()) return Collections.emptySet();
        return new LinkedHashSet<>(section.getRoutesAsStrings(deep));
    }

    /**
     * Checks if the configuration contains a value at the specified path.
     *
     * @param path The path to check
     * @return true if the path exists, false otherwise
     */
    public boolean contains(String path) {
        if (section == null || path == null || path.isEmpty() || !exists()) return false;
        return section.contains(path);
    }

    /**
     * Checks if a configuration value at the specified path is of the given type.
     *
     * @param path The path to check
     * @param type The type to check against
     * @param <T>  The type parameter
     * @return true if the value is of the specified type, false otherwise
     */
    public <T> boolean is(String path, Class<T> type) {
        Object value = getByPath(path);
        return value != null && type.isAssignableFrom(value.getClass());
    }

    /**
     * Checks if the configuration section exists.
     *
     * @return true if the section exists, false otherwise
     */
    public boolean exists() {
        return section != null && file.exists();
    }

    /**
     * Gets the parent configuration section.
     *
     * @return The parent configuration section
     */
    public ConfigSection parent() {
        return currentPath.contains(".") ? file.section(currentPath.substring(0, currentPath.lastIndexOf("."))) : file.root();
    }

    /**
     * Gets a child configuration section at the specified path.
     *
     * @param path The path to the child section
     * @return The child configuration section
     */
    public ConfigSection child(String path) {
        return currentPath.isEmpty() ? file.section(path) : file.section(this.currentPath + "." + path);
    }

    /**
     * Gets the data of this section as a map.
     *
     * @return The data map of this section
     */
    public Map<String, Object> getData() {
        return toMap(section);
    }

    /**
     * Gets the root data of the file as a map.
     *
     * @return The root data map
     */
    public Map<String, Object> getRootData() {
        return toMap(file.getDocument());
    }

    static Map<String, Object> toMap(Section section) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (section == null) return result;

        for (Object key : section.getKeys()) {
            Object value = section.get(Route.fromSingleKey(key));
            result.put(String.valueOf(key), normalize(value));
        }

        return result;
    }

    static Object normalize(Object value) {
        if (value instanceof Section) {
            return toMap((Section) value);
        }

        if (value instanceof Map) {
            Map<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                result.put(String.valueOf(entry.getKey()), normalize(entry.getValue()));
            }
            return result;
        }

        if (value instanceof List) {
            List<Object> result = new ArrayList<>();
            for (Object element : (List<?>) value) {
                result.add(normalize(element));
            }
            return result;
        }

        return value;
    }
}
