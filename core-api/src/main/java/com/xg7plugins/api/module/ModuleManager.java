package com.xg7plugins.api.module;

import com.xg7plugins.api.dependency.DependencyManager;
import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.ReloadCause;
import lombok.*;

import java.util.*;

@RequiredArgsConstructor
public class ModuleManager {

    private final CorePlugin core;

    private final Map<String, ModuleEntry> modules = new LinkedHashMap<>();

    public void registerModules(Module... incoming) {
        Map<String, Module> pending = new LinkedHashMap<>();

        for (Module module : incoming) {
            if (module == null) continue;
            String id = StringCases.toLowerCase(module.getId());
            if (modules.containsKey(id) || pending.containsKey(id)) continue;
            pending.put(id, module);
        }

        if (pending.isEmpty()) return;

        for (Module module : pending.values()) {
            module.onLoad(core);
        }

        List<Module> sorted = sortByDependencies(pending);

        sorted.forEach(this::enableSingle);

    }

    private void enableSingle(Module module) {
        String id = StringCases.toLowerCase(module.getId());
        Plugin host = core.getHost();

        if (!module.canBeEnabled(core)) {
            modules.put(id, new ModuleEntry(module, ModuleState.DISABLED));
            return;
        }

        for (String req : module.getRequiredDependencies()) {
            if (!isEnabled(req)) {
                core.getPluginLogger().warn("load", "Failed to load module '" + id + "': Unable to find required dependency: " + req);
                modules.put(id, new ModuleEntry(module, ModuleState.FAILED));
                return;
            }
        }

        try {

            DependencyManager depManager = core.getDependencyManager();
            if (depManager != null) {
                if (!depManager.loadLibraries(host, module.getLibraryDependencies())) {
                    host.getPluginLogger().warn("modules", "Module '" + id + "' failed to start: could not load required library dependencies.");
                    modules.put(id, new ModuleEntry(module, ModuleState.FAILED));
                    return;
                }

                if (!depManager.loadPlugins(host, module.getPluginDependencies())) {
                    host.getPluginLogger().warn("modules", "Module '" + id + "' failed to start: required plugin dependency is unavailable.");
                    modules.put(id, new ModuleEntry(module, ModuleState.FAILED));
                    return;
                }
            }

            module.getExecutors().forEach((name, exec) -> core.getTaskManager().registerExecutor(name, exec));
            module.getScheduledTasks().forEach(task -> core.getTaskManager().registerTimerTasks(host, task));
            module.getListeners().forEach(listener -> core.getPlatform().getEventBus().registerListener(host, listener));
            module.getCommands().forEach(cmd -> host.getCommandManager().register(cmd));

            module.onEnable(core);

            modules.put(id, new ModuleEntry(module, ModuleState.ENABLED));
            host.getPluginLogger().info("load", "Module '" + id + "' enabled.");

        } catch (Exception e) {
            module.getExecutors().keySet().forEach(name -> core.getTaskManager().removeExecutor(name));
            modules.put(id, new ModuleEntry(module, ModuleState.FAILED));
            host.getPluginLogger().severe("Failed to enable module '" + id + "': " + e.getMessage(), e);
        }
    }

    public void disableAll() {
        Plugin host = core.getHost();

        List<ModuleEntry> entries = new ArrayList<>(modules.values());
        Collections.reverse(entries);

        for (ModuleEntry entry : entries) {
            if (entry.state != ModuleState.ENABLED) continue;

            Module module = entry.module;
            try {
                module.onDisable(core);
                entry.state = ModuleState.DISABLED;
            } catch (Exception e) {
                host.getPluginLogger().severe("Failed to disable module '" + module.getId() + "': " + e.getMessage(), e);
            }
        }
        modules.clear();
    }

    public void reloadAll(ReloadCause cause) {
        for (ModuleEntry entry : modules.values()) {
            if (entry.state == ModuleState.ENABLED) entry.module.onReload(core, cause);
        }
    }

    public void reloadListeners(Plugin plugin) {
        if (plugin == null) return;

        for (ModuleEntry entry : modules.values()) {
            if (entry.state != ModuleState.ENABLED) continue;
            entry.module.getListeners().forEach(listener ->
                    core.getPlatform().getEventBus().registerListener(plugin, listener));
        }
    }

    public boolean isEnabled(String moduleId) {
        if (moduleId == null) return false;
        ModuleEntry entry = modules.get(StringCases.toLowerCase(moduleId));
        return entry != null && entry.state == ModuleState.ENABLED;
    }

    public <T extends Module> Optional<T> getModule(Class<T> moduleClass) {
        for (ModuleEntry entry : modules.values()) {
            if (entry.state == ModuleState.ENABLED && moduleClass.isInstance(entry.module)) {
                return Optional.of(moduleClass.cast(entry.module));
            }
        }
        return Optional.empty();
    }

    public <T extends Module> Optional<T> getModule(String moduleId) {
        if (moduleId == null) return Optional.empty();
        ModuleEntry entry = modules.get(StringCases.toLowerCase(moduleId));
        if (entry != null && entry.state == ModuleState.ENABLED) {
            return Optional.of((T) entry.module);
        }
        return Optional.empty();
    }

    private List<Module> sortByDependencies(Map<String, Module> pending) {
        List<Module> result = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();

        for (Module module : pending.values()) {
            visit(module, pending, visiting, visited, result);
        }
        return result;
    }

    private void visit(Module current, Map<String, Module> pending,
                       Set<String> visiting, Set<String> visited, List<Module> result) {
        String id = StringCases.toLowerCase(current.getId());
        if (visited.contains(id)) return;
        if (!visiting.add(id)) {
            throw new IllegalStateException("Circular dependency detected on Module: " + id);
        }

        Set<String> allDeps = new LinkedHashSet<>();
        allDeps.addAll(current.getRequiredDependencies());
        allDeps.addAll(current.getSoftDependencies());

        for (String depId : allDeps) {
            Module dep = pending.get(StringCases.toLowerCase(depId));
            if (dep != null) {
                visit(dep, pending, visiting, visited, result);
            }
        }

        visiting.remove(id);
        visited.add(id);
        result.add(current);
    }

    public enum ModuleState { ENABLED, DISABLED, FAILED }

    @Data
    @AllArgsConstructor
    private static class ModuleEntry {
        private final Module module;
        private ModuleState state;
    }
}