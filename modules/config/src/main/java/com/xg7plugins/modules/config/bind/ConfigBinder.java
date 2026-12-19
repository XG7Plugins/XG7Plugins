package com.xg7plugins.modules.config.bind;

import com.xg7plugins.api.text.ColorParser;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.modules.config.ConfigManager;
import com.xg7plugins.modules.config.file.ConfigFile;
import com.xg7plugins.modules.config.file.ConfigSection;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.*;

public class ConfigBinder {

    public static void load(ConfigManager manager, Class<?> configClass, boolean isReload) {
        ConfigBind bind = configClass.getAnnotation(ConfigBind.class);
        if (bind == null) {
            throw new IllegalArgumentException(configClass.getSimpleName() + " must be annotated with @ConfigBind");
        }

        ConfigFile file = manager.getConfig(bind.file());
        if (file == null) {
            throw new IllegalStateException("Config file '" + bind.file() + "' is not registered in ConfigManager");
        }

        ConfigSection section = bind.path().isEmpty() ? file.root() : file.section(bind.path());
        boolean classRequiresRestart = configClass.isAnnotationPresent(RequiresRestart.class);
        boolean changed = loadClass(configClass, section, file, isReload, classRequiresRestart);

        if (changed) {
            file.save();
        }
    }

    public static void save(ConfigManager manager, Class<?> configClass) {
        ConfigBind bind = configClass.getAnnotation(ConfigBind.class);
        if (bind == null) return;

        ConfigFile file = manager.getConfig(bind.file());
        if (file == null) return;

        ConfigSection section = bind.path().isEmpty() ? file.root() : file.section(bind.path());
        saveClass(configClass, section);
        file.save();
    }

    private static boolean loadClass(Class<?> clazz, ConfigSection section, ConfigFile file,
                                     boolean isReload, boolean parentRequiresRestart) {
        boolean changed = false;
        boolean classRequiresRestart = parentRequiresRestart || clazz.isAnnotationPresent(RequiresRestart.class);

        for (Field field : getAllFields(clazz)) {
            int modifiers = field.getModifiers();
            if (Modifier.isFinal(modifiers) || Modifier.isTransient(modifiers)) continue;
            if (!Modifier.isStatic(modifiers)) continue;

            field.setAccessible(true);
            String key = StringCases.toKebabCase(field.getName());
            boolean fieldRequiresRestart = classRequiresRestart || field.isAnnotationPresent(RequiresRestart.class);

            try {
                if (BindSection.class.isAssignableFrom(field.getType())) {
                    Object sectionInstance = field.get(null);
                    if (sectionInstance == null) {
                        sectionInstance = field.getType().getDeclaredConstructor().newInstance();
                        field.set(null, sectionInstance);
                    }
                    ConfigSection childSection = section.child(key);
                    changed |= loadInstance(sectionInstance, childSection, file, isReload, fieldRequiresRestart);
                    continue;
                }

                changed |= loadFieldValue(field, null, section, file, key, isReload, fieldRequiresRestart);

            } catch (Exception e) {
                throw new RuntimeException("Failed to load config field: " + field.getName(), e);
            }
        }

        for (Class<?> nested : clazz.getDeclaredClasses()) {
            if (!Modifier.isStatic(nested.getModifiers())) continue;
            String key = StringCases.toKebabCase(nested.getSimpleName());
            changed |= loadClass(nested, section.child(key), file, isReload, classRequiresRestart);
        }

        return changed;
    }

    private static boolean loadInstance(Object instance, ConfigSection section, ConfigFile file,
                                        boolean isReload, boolean parentRequiresRestart) {
        boolean changed = false;
        Class<?> clazz = instance.getClass();
        boolean classRequiresRestart = parentRequiresRestart || clazz.isAnnotationPresent(RequiresRestart.class);

        for (Field field : getAllFields(clazz)) {
            int modifiers = field.getModifiers();
            if (Modifier.isStatic(modifiers) || Modifier.isFinal(modifiers) || Modifier.isTransient(modifiers)) continue;

            field.setAccessible(true);
            String key = StringCases.toKebabCase(field.getName());
            boolean fieldRequiresRestart = classRequiresRestart || field.isAnnotationPresent(RequiresRestart.class);

            try {
                if (BindSection.class.isAssignableFrom(field.getType())) {
                    Object childInstance = field.get(instance);
                    if (childInstance == null) {
                        childInstance = field.getType().getDeclaredConstructor().newInstance();
                        field.set(instance, childInstance);
                    }
                    changed |= loadInstance(childInstance, section.child(key), file, isReload, fieldRequiresRestart);
                    continue;
                }

                changed |= loadFieldValue(field, instance, section, file, key, isReload, fieldRequiresRestart);

            } catch (Exception e) {
                throw new RuntimeException("Failed to load section field: " + field.getName(), e);
            }
        }

        return changed;
    }

    private static boolean loadFieldValue(Field field, Object target, ConfigSection section, ConfigFile file,
                                          String key, boolean isReload, boolean fieldRequiresRestart) throws IllegalAccessException {

        if (Map.class.isAssignableFrom(field.getType())) {
            if (section.contains(key)) {
                Map<String, Object> raw = section.child(key).getData();
                Object newValue = new LinkedHashMap<>(raw);
                Object oldValue = field.get(target);

                if (isReload && fieldRequiresRestart && !Objects.equals(oldValue, newValue)) {
                    warnRequiresRestart(file, section, key, field);
                }
                if (!isReload || !fieldRequiresRestart) {
                    field.set(target, newValue);
                }
                return false;
            }
            Map<?, ?> defaultMap = (Map<?, ?>) field.get(target);
            if (defaultMap != null) defaultMap.forEach((k, v) -> section.set(key + "." + k, v));

            return true;
        }

        if (List.class.isAssignableFrom(field.getType())) {
            if (section.contains(key)) {
                Class<?> elementType = getElementType(field);
                List<?> rawList = section.getList(key, elementType).orElse(Collections.emptyList());
                Object newValue = new ArrayList<>(rawList);
                Object oldValue = field.get(target);

                if (isReload && fieldRequiresRestart && !Objects.equals(oldValue, newValue)) {
                    warnRequiresRestart(file, section, key, field);
                }
                if (!isReload || !fieldRequiresRestart) {
                    field.set(target, newValue);
                }
                return false;
            }
            Object defaultVal = field.get(target);
            if (defaultVal != null) section.set(key, defaultVal);


            return true;
        }

        if (section.contains(key)) {
            Object newValue = section.get(key, field.getType());
            if (newValue != null) {
                Object oldValue = field.get(target);
                if (isReload && fieldRequiresRestart && !Objects.equals(oldValue, newValue)) {
                    warnRequiresRestart(file, section, key, field);
                }
                if (!isReload || !fieldRequiresRestart) {
                    field.set(target, newValue);
                }
            }
            return false;
        }

        Object defaultValue = field.get(target);
        if (defaultValue != null) {
            section.set(key, defaultValue);
        }

        return true;
    }

    private static @NotNull Class<?> getElementType(Field field) {
        Class<?> elementType = Object.class;

        if (field.getGenericType() instanceof ParameterizedType) {
            ParameterizedType paramType = (ParameterizedType) field.getGenericType();
            Type rawElementType = paramType.getActualTypeArguments()[0];

            elementType = rawElementType instanceof Class<?>
                    ? (Class<?>) rawElementType
                    : (Class<?>) ((ParameterizedType) rawElementType).getRawType();
        }
        return elementType;
    }

    private static void saveClass(Class<?> clazz, ConfigSection section) {
        for (Field field : getAllFields(clazz)) {
            int mods = field.getModifiers();
            if (!Modifier.isStatic(mods) || Modifier.isFinal(mods) || Modifier.isTransient(mods)) {
                continue;
            }

            field.setAccessible(true);
            String key = StringCases.toKebabCase(field.getName());

            try {
                Object value = field.get(null);
                if (BindSection.class.isAssignableFrom(field.getType()) && value != null) {
                    saveInstance(value, section.child(key));
                    continue;
                }
                section.set(key, value);
            } catch (IllegalAccessException e) {
                throw new RuntimeException("Failed to save config field: " + field.getName(), e);
            }
        }

        for (Class<?> nested : clazz.getDeclaredClasses()) {
            if (!Modifier.isStatic(nested.getModifiers())) continue;
            saveClass(nested, section.child(StringCases.toKebabCase(nested.getSimpleName())));
        }
    }

    private static void saveInstance(Object instance, ConfigSection section) {
        for (Field field : getAllFields(instance.getClass())) {
            int mods = field.getModifiers();
            if (Modifier.isStatic(mods) || Modifier.isFinal(mods) || Modifier.isTransient(mods)) {
                continue;
            }

            field.setAccessible(true);
            String key = StringCases.toKebabCase(field.getName());

            try {
                Object value = field.get(instance);
                if (BindSection.class.isAssignableFrom(field.getType()) && value != null) {
                    saveInstance(value, section.child(key));
                    continue;
                }
                section.set(key, value);
            } catch (IllegalAccessException e) {
                throw new RuntimeException("Failed to save section field: " + field.getName(), e);
            }
        }
    }

    private static void warnRequiresRestart(ConfigFile file, ConfigSection section, String key, Field field) {
        RequiresRestart meta = field.getAnnotation(RequiresRestart.class);
        String extra = (meta != null && !meta.message().isEmpty()) ? " (" + meta.message() + ")" : "";
        String fullPath = section.getPath().isEmpty() ? key : section.getPath() + "." + key;

        Text message = Text.format("&6The option &e'" + fullPath + "' &6in &f" + file.getName() +
                ".yml &6was changed. A &eserver restart &6is required to apply this change! &f&u" + extra);

        file.getPlugin().getPluginLogger().warn("config", ColorParser.parseAnsi(message.getText()));
        file.getPlugin().getPlatform().broadcastAdmins(message);
    }

    private static List<Field> getAllFields(Class<?> clazz) {
        List<Field> fields = new ArrayList<>();
        Class<?> current = clazz;

        while (current != null && current != Object.class) {
            fields.addAll(Arrays.asList(current.getDeclaredFields()));
            current = current.getSuperclass();
        }

        return fields;
    }
}
