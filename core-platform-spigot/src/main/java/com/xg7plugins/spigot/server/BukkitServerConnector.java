package com.xg7plugins.spigot.server;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.server.ServerConnector;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class BukkitServerConnector implements ServerConnector {

    public static final String BUNGEECORD_CHANNEL = "BungeeCord";

    private final JavaPlugin hostPlugin;
    private final boolean available;

    public BukkitServerConnector(JavaPlugin hostPlugin) {
        this.hostPlugin = hostPlugin;
        this.available = hostPlugin != null && isBungeeCordEnabled() && registerChannel(hostPlugin);
    }

    private static boolean isBungeeCordEnabled() {
        try {
            return Bukkit.spigot().getConfig().getBoolean("settings.bungeecord", false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean registerChannel(JavaPlugin plugin) {
        try {
            Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, BUNGEECORD_CHANNEL);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public boolean connect(PlatformPlayer player, String serverName) {
        if (!available || player == null || serverName == null || serverName.trim().isEmpty()) return false;
        if (!Bukkit.isPrimaryThread()) return false;

        Object handle = player.getHandle();
        if (!(handle instanceof Player)) return false;

        Player bukkitPlayer = (Player) handle;
        if (!bukkitPlayer.isOnline()) return false;

        try {
            ByteArrayOutputStream byteArray = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(byteArray);
            output.writeUTF("Connect");
            output.writeUTF(serverName);
            output.flush();

            bukkitPlayer.sendPluginMessage(hostPlugin, BUNGEECORD_CHANNEL, byteArray.toByteArray());
            return true;
        } catch (IOException e) {
            return false;
        }
    }

}
