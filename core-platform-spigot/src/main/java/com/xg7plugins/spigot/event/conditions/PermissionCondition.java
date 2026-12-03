package com.xg7plugins.spigot.event.conditions;

import com.xg7plugins.api.event.EventCondition;
import com.xg7plugins.api.event.PlatformPlayerEvent;
import com.xg7plugins.api.event.RegisteredHandler;
import com.xg7plugins.api.event.handlers.RequiresPermission;
import com.xg7plugins.api.text.Text;
import org.bukkit.event.player.PlayerEvent;

public class PermissionCondition implements EventCondition {

    public boolean canExecute(RegisteredHandler handler, Object event) {

        if (!handler.hasAnnotation(RequiresPermission.class)) {
            return true;
        }

        String permission = handler.getAnnotation(RequiresPermission.class).value();
        String message = handler.getAnnotation(RequiresPermission.class).messageValue();

        if (permission == null || permission.isEmpty()) {
            return true;
        }

        if (event instanceof PlatformPlayerEvent) {
            PlatformPlayerEvent playerEvent = (PlatformPlayerEvent) event;
            if (!playerEvent.getPlayer().hasPermission(permission)) {
                Text.send(handler.getPlugin(), playerEvent.getPlayer(), message);
                return false;
            }
        }

        if (event instanceof PlayerEvent) {
            PlayerEvent playerEvent = (PlayerEvent) event;
            if (!playerEvent.getPlayer().hasPermission(permission)) {
                Text.send(handler.getPlugin(), playerEvent.getPlayer(), message);
                return false;
            }        }

        return true;
    }

}
