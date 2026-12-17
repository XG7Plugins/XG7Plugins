package com.xg7plugins.api.services.countdown.command.confirm;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import com.xg7plugins.api.utils.reflection.ReflectionObject;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class ConfirmActionHandler {

    private final Plugin plugin;
    private final ConfirmProcessor confirmProcessor;
    private final String confirmId;
    private final boolean isConfirm;

    public CommandState execute(CommandActor actor) {
        if (isConfirm) {
            return confirmProcessor.confirm(plugin, actor, confirmId) ? CommandState.FINE : CommandState.error("command-confirm-none");
        }
        return confirmProcessor.cancel(plugin, actor, confirmId) ? CommandState.fine("command-confirm-cancelled") : CommandState.error("command-confirm-none");

    }

    public static ReflectionMethod createMethod(Plugin plugin, ConfirmProcessor processor, String confirmId, boolean isConfirm) {
        ConfirmActionHandler handler = new ConfirmActionHandler(plugin, processor, confirmId, isConfirm);
        return ReflectionObject.of(handler).getMethod("execute", CommandActor.class);
    }

    public static ReflectionClass getHolderClass() {
        return ReflectionClass.of(ConfirmActionHandler.class);
    }
}
