package com.xg7plugins.modules.database.query;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.utils.time.Time;
import com.xg7plugins.modules.database.DatabaseManager;
import com.xg7plugins.modules.database.entity.Column;
import com.xg7plugins.modules.database.entity.Entity;
import com.xg7plugins.modules.database.entity.Pkey;
import com.xg7plugins.modules.database.entity.Table;
import com.xg7plugins.modules.database.processor.IllegalEntityException;
import com.xg7plugins.modules.database.processor.TableCreator;

import java.lang.reflect.*;
import java.util.*;

public class QueryResult {

    private final Plugin plugin;
    private final DatabaseManager databaseManager;
    private Iterator<Map<String, Object>> resultsMap;

    public QueryResult(Plugin plugin, DatabaseManager databaseManager, Iterator<Map<String, Object>> resultsMap) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.resultsMap = resultsMap;
    }

    public Map<String, Object> next() {
        return resultsMap.next();
    }

    public boolean hasNext() {
        return resultsMap != null && resultsMap.hasNext();
    }

    public Iterator<Map<String, Object>> cloneMap() {
        List<Map<String, Object>> cloneResultsMap = new ArrayList<>();

        while (resultsMap.hasNext()) {
            cloneResultsMap.add(resultsMap.next());
        }

        this.resultsMap = cloneResultsMap.iterator();

        return cloneResultsMap.iterator();
    }

    public <T extends Entity<?>> T get(Class<T> clazz) throws Exception {
        if (resultsMap == null || !resultsMap.hasNext()) return null;

        return get(clazz, resultsMap.next(), true);
    }

    public <T extends Entity<?>> List<T> getList(Class<T> clazz) throws Exception {
        List<T> list = new ArrayList<>();
        while (resultsMap != null && resultsMap.hasNext()) {
            Map<String, Object> result = resultsMap.next();
            T entity = get(clazz, result, true);
            if (entity != null) list.add(entity);
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private <T extends Entity<?>> T get(Class<T> clazz, Map<String, Object> result, boolean cache)
            throws NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException, IllegalEntityException {

        try {
            clazz.getDeclaredConstructor();
        } catch (NoSuchMethodException e) {
            throw new IllegalEntityException(clazz);
        }

        if (result == null) return null;

        Constructor<?> constructor = clazz.getDeclaredConstructor();
        constructor.setAccessible(true);
        T instance = (T) constructor.newInstance();

        Object id = null;

        String tableName = resolveTableName(clazz);

        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);

            int mods = field.getModifiers();
            if (Modifier.isTransient(mods) || Modifier.isStatic(mods) || field.isSynthetic()) continue;

            String fieldName = resolveColumnName(field);

            if (field.isAnnotationPresent(Pkey.class)) {
                id = lookup(result, tableName, fieldName);
            }

            if (Collection.class.isAssignableFrom(field.getType())) {
                ParameterizedType listType = (ParameterizedType) field.getGenericType();
                Type type = listType.getActualTypeArguments()[0];

                if (!(type instanceof Class) || !Entity.class.isAssignableFrom((Class<?>) type)) continue;

                Class<? extends Entity<?>> childClass = (Class<? extends Entity<?>>) type;
                Collection<Entity<?>> list = Set.class.isAssignableFrom(field.getType()) ? new LinkedHashSet<>() : new ArrayList<>();

                Iterator<Map<String, Object>> clonedResultsMap = cloneMap();
                while (clonedResultsMap.hasNext()) {
                    Map<String, Object> clonedResult = clonedResultsMap.next();
                    Entity<?> child = get(childClass, clonedResult, false);
                    if (child != null) list.add(child);
                }

                field.set(instance, list);
                continue;
            }

            Object value = lookup(result, tableName, fieldName);

            if (TableCreator.getSQLType(field.getType(), 0) == null) {
                Constructor<?> constructorOfObject = field.getType().getDeclaredConstructor();
                constructorOfObject.setAccessible(true);
                Object nestedInstance = constructorOfObject.newInstance();

                for (Field nestedField : nestedInstance.getClass().getDeclaredFields()) {
                    nestedField.setAccessible(true);

                    int nestedMods = nestedField.getModifiers();
                    if (Modifier.isTransient(nestedMods) || Modifier.isStatic(nestedMods) || nestedField.isSynthetic()) continue;

                    String nestedFieldName = resolveColumnName(nestedField);

                    Object nestedValue = lookup(result, tableName, nestedFieldName);
                    setField(nestedField, nestedInstance, nestedValue);
                }

                field.set(instance, nestedInstance);
                continue;
            }

            setField(field, instance, value);

            if (field.isAnnotationPresent(Pkey.class)) {
                id = field.get(instance);
            }
        }

        if (cache && id != null && databaseManager != null) {
            databaseManager.cacheEntity(plugin, clazz, id, instance);
        }

        return instance;
    }

    private static String resolveTableName(Class<?> clazz) {
        Table table = clazz.getAnnotation(Table.class);
        return (table != null && !table.name().isEmpty())
                ? table.name().toLowerCase(Locale.ROOT)
                : StringCases.toSnakeCase(clazz.getSimpleName());
    }

    private static String resolveColumnName(Field field) {
        Column column = field.getAnnotation(Column.class);
        return (column != null && !column.name().isEmpty())
                ? column.name().toLowerCase(Locale.ROOT)
                : StringCases.toSnakeCase(field.getName());
    }

    private static Object lookup(Map<String, Object> result, String tableName, String column) {
        if (result == null) return null;

        String qualified = StringCases.toLowerCase(tableName + "." + column);
        if (result.containsKey(qualified)) return result.get(qualified);

        String plain = StringCases.toLowerCase(column);
        if (result.containsKey(plain)) return result.get(plain);

        for (Map.Entry<String, Object> entry : result.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(qualified) || entry.getKey().equalsIgnoreCase(plain)) {
                return entry.getValue();
            }
        }

        return null;
    }

    private void setField(Field field, Object instance, Object value) throws IllegalAccessException {
        if (value == null) {
            if (!field.getType().isPrimitive()) field.set(instance, null);
            return;
        }

        Class<?> type = field.getType();

        if (type.isAssignableFrom(value.getClass())) {
            field.set(instance, value);
            return;
        }

        if (UUID.class.isAssignableFrom(type)) {
            field.set(instance, UUID.fromString(value.toString()));
            return;
        }

        if (type == boolean.class || type == Boolean.class) {
            if (value instanceof Number) {
                field.set(instance, ((Number) value).intValue() != 0);
            } else {
                field.set(instance, Boolean.parseBoolean(value.toString()));
            }
            return;
        }

        if (type == float.class || type == Float.class) {
            field.set(instance, ((Number) value).floatValue());
            return;
        }

        if (type == double.class || type == Double.class) {
            field.set(instance, ((Number) value).doubleValue());
            return;
        }

        if (type == int.class || type == Integer.class) {
            field.set(instance, ((Number) value).intValue());
            return;
        }

        if (type == long.class || type == Long.class) {
            field.set(instance, ((Number) value).longValue());
            return;
        }

        if (type == short.class || type == Short.class) {
            field.set(instance, ((Number) value).shortValue());
            return;
        }

        if (type == byte.class || type == Byte.class) {
            field.set(instance, ((Number) value).byteValue());
            return;
        }

        if (type == char.class || type == Character.class) {
            if (value instanceof Number) {
                field.set(instance, (char) ((Number) value).intValue());
            } else {
                String str = value.toString();
                field.set(instance, str.isEmpty() ? '\0' : str.charAt(0));
            }
            return;
        }

        if (Time.class.isAssignableFrom(type)) {
            field.set(instance, Time.of(((Number) value).longValue()));
            return;
        }

        if (type.isEnum()) {
            for (Object constant : type.getEnumConstants()) {
                if (constant.toString().equalsIgnoreCase(value.toString())) {
                    field.set(instance, constant);
                    return;
                }
            }
            field.set(instance, null);
            return;
        }

        field.set(instance, value);
    }
}