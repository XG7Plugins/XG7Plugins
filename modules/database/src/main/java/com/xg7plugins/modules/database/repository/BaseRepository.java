package com.xg7plugins.modules.database.repository;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.database.entity.Entity;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

@Getter
@AllArgsConstructor(access = AccessLevel.PROTECTED)
public class BaseRepository<ID, T extends Entity<?>> implements Repository<ID, T> {

    private final Class<T> entityClass;
    private final Plugin plugin;

    protected BaseRepository(Plugin plugin) {
        this.plugin = plugin;
        this.entityClass = resolveEntityClass();
    }

    @SuppressWarnings("unchecked")
    private Class<T> resolveEntityClass() {
        Type superType = getClass().getGenericSuperclass();
        if (superType instanceof ParameterizedType) {
            Type[] args = ((ParameterizedType) superType).getActualTypeArguments();
            if (args.length > 1 && args[1] instanceof Class) {
                return (Class<T>) args[1];
            }
        }
        throw new IllegalStateException("Could not find Class<T> for " + getClass().getName() + ". Use the class specific constructor.");
    }

}
