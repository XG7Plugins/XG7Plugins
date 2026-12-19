package com.xg7plugins.modules.database.query;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.Pair;
import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.utils.time.Time;
import com.xg7plugins.modules.database.DatabaseManager;
import com.xg7plugins.modules.database.DatabaseModule;
import com.xg7plugins.modules.database.entity.Column;
import com.xg7plugins.modules.database.entity.Entity;
import com.xg7plugins.modules.database.entity.FKey;
import com.xg7plugins.modules.database.entity.Pkey;
import com.xg7plugins.modules.database.entity.Table;
import com.xg7plugins.modules.database.processor.TableCreator;
import lombok.Getter;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.util.*;
import java.util.function.Consumer;

public class Transaction {

    @Getter
    private final Plugin plugin;

    @Getter
    private Runnable success;

    @Getter
    private Consumer<Exception> error;

    private Type type;

    private String table;
    private final List<String> columns = new ArrayList<>();
    @Getter
    private final List<Object> params = new ArrayList<>();

    @Getter
    private final List<Pair<String, List<Object>>> queries = new ArrayList<>();
    private String condition;

    public Transaction(Plugin plugin) {
        this.plugin = plugin;
    }

    public static Transaction create(Plugin plugin) {
        return new Transaction(plugin);
    }

    public static Transaction createTransaction(Plugin plugin, Entity<?> entity, Type type) throws Exception {
        Transaction transaction = new Transaction(plugin);

        List<Pair<Type, Entity<?>>> entitiesToUpdate = new ArrayList<>();
        entitiesToUpdate.add(new Pair<>(type, entity));

        int index = 0;
        while (index < entitiesToUpdate.size()) {
            Type currentType = entitiesToUpdate.get(index).getFirst();
            Entity<?> entityToUpdate = entitiesToUpdate.get(index).getSecond();

            @SuppressWarnings("unchecked")
            Class<? extends Entity<?>> entityClass = (Class<? extends Entity<?>>) entityToUpdate.getClass();
            String tableName = resolveTableName(entityClass);

            transaction.setType(currentType);
            transaction.onTable(tableName);

            String idName = null;
            Object idValue = null;

            for (Field field : entityClass.getDeclaredFields()) {
                if (field.isAnnotationPresent(Pkey.class)) {
                    field.setAccessible(true);
                    idName = resolveColumnName(field);
                    idValue = field.get(entityToUpdate);
                    break;
                }
            }

            if (currentType == Type.DELETE) {
                if (idName == null || idValue == null) {
                    throw new IllegalStateException("Primary key not found for " + entityClass.getSimpleName());
                }
                transaction.where(idName + " = ?");
                transaction.params(idValue);
                transaction.newCommand();
                index++;
                continue;
            }

            for (Field field : entityClass.getDeclaredFields()) {
                field.setAccessible(true);

                int mods = field.getModifiers();
                if (Modifier.isTransient(mods) || Modifier.isStatic(mods) || field.isSynthetic()) continue;

                Object value = field.get(entityToUpdate);
                if (value == null) continue;

                if (Collection.class.isAssignableFrom(field.getType())) {
                    java.lang.reflect.Type genericType = field.getGenericType();
                    if (!(genericType instanceof ParameterizedType)) continue;

                    Class<?> genericClass = (Class<?>) ((ParameterizedType) genericType).getActualTypeArguments()[0];
                    if (!Entity.class.isAssignableFrom(genericClass)) continue;

                    @SuppressWarnings("unchecked")
                    Class<? extends Entity<?>> childClass = (Class<? extends Entity<?>>) genericClass;

                    @SuppressWarnings("unchecked")
                    List<? extends Entity<?>> objectList = (List<? extends Entity<?>>) value;

                    if (currentType != Type.UPDATE) {
                        for (Entity<?> object : objectList) {
                            entitiesToUpdate.add(new Pair<>(currentType, object));
                        }
                        continue;
                    }

                    String childFkColumn = null;
                    for (Field childField : childClass.getDeclaredFields()) {
                        childField.setAccessible(true);

                        int childMods = childField.getModifiers();
                        if (Modifier.isTransient(childMods) || Modifier.isStatic(childMods) || childField.isSynthetic()) continue;

                        if (childField.isAnnotationPresent(FKey.class)
                                && childField.getAnnotation(FKey.class).origin_table().equals(entityClass)) {
                            childFkColumn = resolveColumnName(childField);
                            break;
                        }
                    }

                    if (childFkColumn == null || idValue == null) continue;

                    QueryResult result = Query.selectFrom(plugin, childClass)
                            .allColumns()
                            .where(childFkColumn + " = ?")
                            .params(idValue)
                            .process();

                    List<Entity<?>> databaseList = new ArrayList<>();
                    while (result.hasNext()) {
                        Entity<?> entityFromDb = result.get(childClass);
                        if (entityFromDb != null) databaseList.add(entityFromDb);
                    }

                    for (Entity<?> object : objectList) {
                        boolean exists = databaseList.stream().anyMatch(object::equals);
                        entitiesToUpdate.add(new Pair<>(exists ? Type.UPDATE : Type.INSERT, object));
                        if (exists) databaseList.removeIf(object::equals);
                    }

                    for (Entity<?> object : databaseList) {
                        entitiesToUpdate.add(new Pair<>(Type.DELETE, object));
                    }

                    continue;
                }

                if (field.isAnnotationPresent(Pkey.class) && currentType == Type.UPDATE) {
                    continue;
                }

                if (TableCreator.getSQLType(field.getType(), 0) == null) {
                    for (Field nestedField : field.getType().getDeclaredFields()) {
                        nestedField.setAccessible(true);

                        int nestedMods = nestedField.getModifiers();
                        if (Modifier.isTransient(nestedMods) || Modifier.isStatic(nestedMods) || nestedField.isSynthetic()) continue;

                        String nestedColumnName = resolveColumnName(nestedField);
                        Object nestedValue = nestedField.get(value);

                        transaction.addColumns(nestedColumnName);
                        addParam(transaction, nestedField, nestedValue);
                    }
                    continue;
                }

                String columnName = resolveColumnName(field);

                transaction.addColumns(columnName);
                addParam(transaction, field, value);
            }

            if (currentType != Type.INSERT) {
                if (idName == null) {
                    throw new IllegalStateException("Primary key not found for " + entityClass.getSimpleName());
                }
                transaction.where(idName + " = ?");
                transaction.params(idValue);
            }

            transaction.newCommand();
            index++;
        }

        return transaction;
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

    private static void addParam(Transaction transaction, Field field, Object value) {
        if (value == null) {
            transaction.params((Object) null);
            return;
        }
        if (Time.class.isAssignableFrom(field.getType()) && value instanceof Time) {
            transaction.params(((Time) value).toMilliseconds());
            return;
        }
        transaction.params(value);
    }

    public static Transaction update(Plugin plugin, Entity<?> entity) throws Exception {
        return createTransaction(plugin, entity, Type.UPDATE);
    }

    public static Transaction insert(Plugin plugin, Entity<?> entity) throws Exception {
        return createTransaction(plugin, entity, Type.INSERT);
    }

    public static Transaction delete(Plugin plugin, Entity<?> entity) throws Exception {
        return createTransaction(plugin, entity, Type.DELETE);
    }

    public Transaction newCommand() {
        this.queries.add(new Pair<>(type.buildQuery(table, columns, condition), new ArrayList<>(params)));
        this.params.clear();
        this.columns.clear();
        this.table = null;
        this.condition = null;
        return this;
    }

    @SafeVarargs
    public final Transaction addCommands(Pair<String, List<Object>>... commands) {
        this.queries.addAll(Arrays.asList(commands));
        return this;
    }

    public Transaction onTable(String tableName) {
        this.table = tableName;
        return this;
    }

    public Transaction setType(Type type) {
        this.type = type;
        return this;
    }

    public Transaction addColumns(String... columns) {
        this.columns.addAll(Arrays.asList(columns));
        return this;
    }

    public Transaction where(String condition) {
        this.condition = condition;
        return this;
    }

    public Transaction params(Object... params) {
        Collections.addAll(this.params, params);
        return this;
    }

    public Transaction onSuccess(Runnable success) {
        this.success = success;
        return this;
    }

    public Transaction onError(Consumer<Exception> error) {
        this.error = error;
        return this;
    }

    public Transaction update() {
        this.type = Type.UPDATE;
        return this;
    }

    public Transaction insert() {
        this.type = Type.INSERT;
        return this;
    }

    public Transaction delete() {
        this.type = Type.DELETE;
        return this;
    }

    public Transaction process() throws Exception {
        return process(DatabaseModule.manager());
    }

    public Transaction process(DatabaseManager manager) throws Exception {
        manager.getProcessor().processTransaction(this);
        return this;
    }

    public enum Type {
        INSERT,
        UPDATE,
        DELETE;

        public String buildQuery(String table, List<String> columns, String condition) {
            StringBuilder query = new StringBuilder();

            if (table == null) {
                throw new IllegalArgumentException("Table name cannot be null");
            }

            switch (this) {
                case INSERT:
                    query.append("INSERT INTO ").append(table).append(" (");

                    for (int i = 0; i < columns.size(); i++) {
                        query.append(columns.get(i));
                        if (i < columns.size() - 1) query.append(", ");
                    }

                    query.append(") VALUES (");
                    for (int i = 0; i < columns.size(); i++) {
                        query.append("?");
                        if (i < columns.size() - 1) query.append(", ");
                    }
                    query.append(")");

                    return query.toString();

                case UPDATE:
                    query.append("UPDATE ").append(table).append(" SET ");

                    for (int i = 0; i < columns.size(); i++) {
                        query.append(columns.get(i)).append(" = ?");
                        if (i < columns.size() - 1) query.append(", ");
                    }

                    if (condition != null) query.append(" WHERE ").append(condition);

                    return query.toString();

                case DELETE:
                    query.append("DELETE FROM ").append(table);

                    if (condition != null) query.append(" WHERE ").append(condition);

                    return query.toString();

                default:
                    return "null";
            }
        }
    }
}