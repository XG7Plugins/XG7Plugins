package com.xg7plugins.api.dependency;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.server.MinecraftVersion;
import com.xg7plugins.api.utils.http.HTTP;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import lombok.Getter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Getter
public class DependencyManager {

    private final PlatformPluginHandler handler;
    private final MinecraftVersion serverVersion;
    private final File libsFolder;

    private final Map<String, PluginDependency> loadedPlugins = new ConcurrentHashMap<>();
    private final Map<String, LibraryDependency> loadedLibraries = new ConcurrentHashMap<>();

    public DependencyManager(PlatformPluginHandler handler, MinecraftVersion serverVersion, File dataFolder) {
        this.handler = handler;
        this.serverVersion = serverVersion;
        this.libsFolder = new File(dataFolder, "libs");
    }

    public boolean isPluginLoaded(String id) {
        return loadedPlugins.containsKey(id) || handler.isNativePluginLoaded(id);
    }

    public boolean isLibraryLoaded(String id) {
        return loadedLibraries.containsKey(id);
    }


    public boolean loadPlugins(Plugin plugin, List<PluginDependency> dependencies) {
        if (dependencies == null || dependencies.isEmpty()) return true;

        boolean allRequiredOk = true;
        for (PluginDependency dep : dependencies) {
            if (dep == null || !dep.appliesTo(serverVersion)) continue;

            if (!loadPlugin(plugin, dep) && dep.isRequired()) {
                allRequiredOk = false;
            }
        }
        return allRequiredOk;
    }

    private boolean loadPlugin(Plugin plugin, PluginDependency dep) {
        if (handler.isNativePluginLoaded(dep.getId())) {
            loadedPlugins.put(dep.getId(), dep);
            return true;
        }

        if (dep.getDownloadUrl() == null || dep.getDownloadUrl().isEmpty()) {
            plugin.getPluginLogger().warn("dependencies",
                    "Plugin/mod dependency '" + dep.getId() + "' not found and has no download URL.");
            return false;
        }

        File pluginsFolder = handler.getPluginsFolder().orElse(null);
        if (pluginsFolder == null) {
            plugin.getPluginLogger().warn("dependencies",
                    "Platform does not support downloading plugin/mod: " + dep.getId());
            return false;
        }

        File target = new File(pluginsFolder, dep.getId() + ".jar");
        boolean downloadedNow = false;

        if (!target.exists()) {
            if (!download(plugin, dep, target)) return false;
            downloadedNow = true;
        }


        boolean ok = handler.loadNativePlugin(target);
        if (ok) {
            loadedPlugins.put(dep.getId(), dep);
            if (downloadedNow) plugin.getPluginLogger().log("§ePlugin dependency §b'" + dep.getId() + "' §ewas downloaded and loaded. A server restart is recommended to ensure proper initialization.");
        } else {
            if (downloadedNow) plugin.getPluginLogger().log("§ePlugin dependency §b'" + dep.getId() + "' §ewas downloaded, but could not be loaded at runtime. Please restart the server.");
            else plugin.getPluginLogger().severe("Failed to load plugin dependency: " + dep.getId());
        }

        return ok;
    }

    public boolean loadLibraries(Plugin plugin, List<LibraryDependency> dependencies) {
        if (dependencies == null || dependencies.isEmpty()) return true;

        boolean allRequiredOk = true;
        for (LibraryDependency dep : dependencies) {
            if (dep == null || !dep.appliesTo(serverVersion)) continue;

            if (!loadLibrary(plugin, dep) && dep.isRequired()) {
                allRequiredOk = false;
            }
        }

        return allRequiredOk;
    }

    private boolean loadLibrary(Plugin plugin, LibraryDependency dep) {
        if (loadedLibraries.containsKey(dep.getId())) return true;

        if (dep.getTestClass() != null && ReflectionClass.exists(dep.getTestClass())) {
            loadedLibraries.put(dep.getId(), dep);
            return true;
        }

        if (!libsFolder.exists() && !libsFolder.mkdirs()) {
            plugin.getPluginLogger().severe("Could not create libs folder: " + libsFolder.getPath());
            return false;
        }

        File target = new File(libsFolder, dep.getId() + ".jar");
        if (!target.exists()) {
            if (dep.getDownloadUrl() == null || dep.getDownloadUrl().isEmpty()) return false;

            if (!download(plugin, dep, target)) return false;
        }

        boolean ok = handler.loadLibrary(target);
        if (ok && dep.getTestClass() != null) ok = ReflectionClass.exists(dep.getTestClass());


        if (ok) loadedLibraries.put(dep.getId(), dep);
        else plugin.getPluginLogger().severe("Failed to load library dependency: " + dep.getId());

        return ok;
    }

    private boolean download(Plugin plugin, Dependency dep, File target) {
        plugin.getPluginLogger().info("dependencies", "Downloading dependency: " + dep.getId() + "...");

        try (InputStream in = HTTP.get(dep.getDownloadUrl()).getInputStream();
             FileOutputStream out = new FileOutputStream(target)) {

            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }

            plugin.getPluginLogger().info("dependencies", "Downloaded dependency '" + dep.getId() + "' successfully.");
            return true;
        } catch (Exception e) {
            plugin.getPluginLogger().severe("Error downloading dependency '" + dep.getId() + "'", e);
            if (target.exists()) target.delete();
            return false;
        }
    }
}