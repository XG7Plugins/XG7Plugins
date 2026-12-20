package com.xg7plugins.modules.database.repository;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.database.DatabaseManager;
import com.xg7plugins.modules.database.DatabaseModule;
import com.xg7plugins.modules.database.entity.Entity;
import com.xg7plugins.modules.database.query.Query;
import com.xg7plugins.modules.database.query.Transaction;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface Repository<ID, T extends Entity<?>> {

    default DatabaseManager getDatabaseManager() {
        return DatabaseModule.manager();
    }

    default boolean add(T entity) throws Exception {
        if (entity == null || entity.getID() == null) {
            throw new NullPointerException("Entity is null");
        }

        Plugin plugin = getPlugin();
        DatabaseManager manager = getDatabaseManager();

        plugin.getPluginLogger().info("database", "Adding new " + getEntityClass().getSimpleName() + " with entity id " + entity.getID() + "...");

        if (manager.getProcessor().exists(plugin, getEntityClass(), entity.getID())) return true;

        try {
            Transaction.createTransaction(plugin, entity, Transaction.Type.INSERT).process(manager);
            manager.cacheEntity(plugin, getEntityClass(), entity.getID(), entity);
            plugin.getPluginLogger().info("database", "Added!");
            return true;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    default CompletableFuture<Boolean> addAsync(T entity) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return add(entity);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, DatabaseModule.databaseExecutor());
    }

    @SuppressWarnings("unchecked")
    default T get(ID id) {
        if (id == null) return null;

        Plugin plugin = getPlugin();
        DatabaseManager manager = getDatabaseManager();

        plugin.getPluginLogger().info("database", "Getting " + getEntityClass().getSimpleName() + " with id " + id + "...");

        if (manager.containsCachedEntity(plugin, getEntityClass(), id).join()) {
            return manager.getCachedEntity(plugin, getEntityClass(), id).join();
        }

        try {
            return Query.selectFrom(plugin, getEntityClass(), id).process(manager).get(getEntityClass());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    default CompletableFuture<T> getAsync(ID id) {
        return CompletableFuture.supplyAsync(() -> get(id), DatabaseModule.databaseExecutor());
    }

    default List<T> getAll() {
        Plugin plugin = getPlugin();
        DatabaseManager manager = getDatabaseManager();

        plugin.getPluginLogger().info("database", "Getting all " + getEntityClass().getSimpleName() + " from database...");

        try {
            return Query.selectAllFrom(plugin, getEntityClass()).process(manager).getList(getEntityClass());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    default CompletableFuture<List<T>> getAllAsync() {
        return CompletableFuture.supplyAsync(this::getAll, DatabaseModule.databaseExecutor());
    }

    default boolean update(T entity) {
        if (entity == null) {
            throw new NullPointerException("Entity is null");
        }

        Plugin plugin = getPlugin();
        DatabaseManager manager = getDatabaseManager();

        plugin.getPluginLogger().info("database", "Updating " + getEntityClass().getSimpleName() + " with id " + entity.getID() + "...");

        try {
            Transaction.update(plugin, entity).process(manager);
            manager.cacheEntity(plugin, getEntityClass(), entity.getID(), entity);
            plugin.getPluginLogger().info("database", "Updated!");
            return true;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    default CompletableFuture<Boolean> updateAsync(T entity) {
        return CompletableFuture.supplyAsync(() -> update(entity), DatabaseModule.databaseExecutor());
    }

    default boolean delete(T entity) {
        if (entity == null) {
            throw new NullPointerException("Entity is null");
        }

        Plugin plugin = getPlugin();
        DatabaseManager manager = getDatabaseManager();

        plugin.getPluginLogger().info("database", "Deleting " + getEntityClass().getSimpleName() + " with id " + entity.getID() + "...");

        try {
            Transaction.delete(plugin, entity).process(manager);
            manager.unCacheEntity(plugin, getEntityClass(), entity.getID());
            plugin.getPluginLogger().info("database", "Deleted!");
            return true;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    default CompletableFuture<Boolean> deleteAsync(T entity) {
        return CompletableFuture.supplyAsync(() -> delete(entity), DatabaseModule.databaseExecutor());
    }

    Plugin getPlugin();

    @SuppressWarnings("unchecked")
    default Class<T> getEntityClass() {
        Type superType = getClass().getGenericSuperclass();
        if (superType instanceof ParameterizedType) {
            ParameterizedType pt = (ParameterizedType) superType;
            if (pt.getActualTypeArguments().length > 1) {
                return (Class<T>) pt.getActualTypeArguments()[1];
            }
        }

        for (Type iface : getClass().getGenericInterfaces()) {
            if (iface instanceof ParameterizedType) {
                ParameterizedType pt = (ParameterizedType) iface;
                if (pt.getActualTypeArguments().length > 1) {
                    return (Class<T>) pt.getActualTypeArguments()[1];
                }
            }
        }

        throw new IllegalStateException("Could not find Class<T> for " + getClass().getName() + ". Override it.");
    }
}
