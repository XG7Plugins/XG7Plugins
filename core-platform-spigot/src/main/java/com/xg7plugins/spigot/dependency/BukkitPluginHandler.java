package com.xg7plugins.spigot.dependency;

import com.xg7plugins.api.dependency.PlatformPluginHandler;
import com.xg7plugins.spigot.platform.BukkitPlatform;
import lombok.AllArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.plugin.InvalidDescriptionException;
import org.bukkit.plugin.InvalidPluginException;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Optional;

@AllArgsConstructor
public class BukkitPluginHandler implements PlatformPluginHandler {

    private final BukkitPlatform platform;

    @Override
    public Optional<File> getPluginsFolder() {
        return Optional.ofNullable(platform.getCore().getHost().getDataFolder().getParentFile());
    }

    @Override
    public boolean loadNativePlugin(File jarFile) {
        if (jarFile == null || !jarFile.exists()) return false;

        try {
            Plugin loaded = Bukkit.getPluginManager().loadPlugin(jarFile);
            if (loaded != null) {
                loaded.onLoad();
                return true;
            }
        } catch (InvalidPluginException | InvalidDescriptionException e) {
            platform.getCore().getPluginLogger().severe("Failed to load native plugin from " + jarFile.getName(), e);
        }
        return false;

    }

    @Override
    public void enableNativePlugin(Object handle) {
        if (!(handle instanceof Plugin)) return;
        Plugin plugin = (Plugin) handle;
        if (!plugin.isEnabled()) Bukkit.getPluginManager().enablePlugin(plugin);

    }

    @Override
    public void disableNativePlugin(Object handle) {
        if (!(handle instanceof Plugin)) return;
        Plugin plugin = (Plugin) handle;
        if (plugin.isEnabled()) Bukkit.getPluginManager().disablePlugin(plugin);
    }

    @Override
    public boolean isNativePluginLoaded(String id) {
        return Bukkit.getPluginManager().isPluginEnabled(id);
    }

    @Override
    public boolean loadLibrary(File jarFile) {
        if (jarFile == null || !jarFile.exists()) return false;

        try {
            URL url = jarFile.toURI().toURL();
            ClassLoader classLoader = platform.getClass().getClassLoader();

            if (classLoader instanceof URLClassLoader) {
                Method addURL = URLClassLoader.class.getDeclaredMethod("addURL", URL.class);
                addURL.setAccessible(true);
                addURL.invoke(classLoader, url);
                return true;
            }
        } catch (Throwable e) {
            platform.getCore().getPluginLogger().severe("Failed to load library " + jarFile.getName() + " into ClassLoader", e);
        }
        return false;
    }
}
