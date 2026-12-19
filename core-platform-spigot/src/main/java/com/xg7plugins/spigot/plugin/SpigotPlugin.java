package com.xg7plugins.spigot.plugin;

import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.PluginLogger;
import com.xg7plugins.spigot.platform.BukkitPlatform;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

@Setter
@Getter
public abstract class SpigotPlugin extends JavaPlugin implements Plugin {

    private volatile boolean pluginEnabled = true;

    protected final BukkitPlatform platform = createPlatform();
    protected final PluginLogger pluginLogger = new PluginLogger(this, Bukkit.getLogger());
    protected final CommandManager commandManager = new CommandManager(this);

    @Override
    public Platform getPlatform() {
        return platform;
    }

    @Override
    public Object getHandle() {
        return this;
    }

    @Override
    public void onLoad() {
        if (!CorePlugin.isInitialized()) CorePlugin.initialize(platform, this);
        CorePlugin.get().loadPlugin(this);
    }


    @Override
    public void onEnable() {
        CorePlugin.get().enablePlugin(this);
    }

    @Override
    public void onDisable() {
        if (CorePlugin.isInitialized()) {
            CorePlugin.get().disablePlugin(this);
            CorePlugin.shutdown(this);
        }

    }

    private static BukkitPlatform createPlatform() {
        if (BukkitPlatform.isFolia()) {
            try {
                return (BukkitPlatform) Class.forName("com.xg7plugins.folia.platform.FoliaPlatform")
                        .getDeclaredConstructor()
                        .newInstance();
            } catch (Exception e) {
                Bukkit.getLogger().warning("[7Core] Failed to initialize FoliaPlatform, "
                        + "falling back to BukkitPlatform: " + e.getMessage());
            }
        }
        return new BukkitPlatform();
    }
}
