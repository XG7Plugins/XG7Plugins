package com.xg7plugins;

import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.event.handlers.EventHandler;
import com.xg7plugins.api.event.handlers.RequiresPermission;
import com.xg7plugins.api.text.Text;
import org.bukkit.event.player.PlayerMoveEvent;

public class TestListener implements Listener {

    @EventHandler
    @RequiresPermission(value = "test.permission", messageValue = "&cYou don't have permission to test this! %player%")
    public void onMove(PlayerMoveEvent event) {
        System.out.println("Player moved: " + event.getPlayer().getName());
        System.out.println("Has permission: " + event.getPlayer().hasPermission("test.permission"));

        Text.format("Player %player% moved!").send(event.getPlayer());
    }

}
