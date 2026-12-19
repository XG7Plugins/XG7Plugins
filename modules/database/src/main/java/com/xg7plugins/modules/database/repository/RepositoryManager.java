package com.xg7plugins.modules.database.repository;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.database.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class RepositoryManager {

    private final Map<Class<? extends Repository>, Repository> repositories = new ConcurrentHashMap<>();

    public void registerRepository(Repository<?, ?> repository) {
        if (repository == null) return;
        repositories.put(repository.getClass(), repository);
    }

    @SuppressWarnings("unchecked")
    public <ID, T extends Entity<?>, U extends Repository<ID, T>> U getRepository(Class<U> repositoryClass) {
        return repositoryClass.cast(repositories.get(repositoryClass));
    }

    public List<Repository> getAllRepositories() {
        return new ArrayList<>(repositories.values());
    }

    public List<Repository> getAllRepositoriesByPlugin(Plugin plugin) {
        if (plugin == null) return new ArrayList<>();
        return repositories.values().stream()
                .filter(repository -> repository.getPlugin() != null
                        && repository.getPlugin().id().equalsIgnoreCase(plugin.id()))
                .collect(Collectors.toList());
    }

    public void clear() {
        repositories.clear();
    }
}
