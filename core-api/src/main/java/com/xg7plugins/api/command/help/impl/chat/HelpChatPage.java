package com.xg7plugins.api.command.help.impl.chat;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.Text;

import java.util.List;

/**
 * Represents a paginated or static chat help page composed of {@link Text} lines.
 */
public interface HelpChatPage {

    List<Text> getComponents(CommandActor actor);

    String getId();

    default void send(CommandActor actor) {
        send(null, actor);
    }

    default void send(Plugin plugin, CommandActor actor) {
        if (actor == null) return;
        List<Text> components = getComponents(actor);
        if (components == null) return;
        components.forEach(c -> c.send(plugin, actor));
    }
}
