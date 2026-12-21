package com.xg7plugins.api.command.completer;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandTabCompleterAntiTabTest {

    @AfterEach
    void reset() {
        CommandManager.setAntiTabEnabled(true);
    }

    @Test
    void filtersCommandsWithoutPermissionWhenAntiTabIsEnabled() {
        CommandManager manager = createManagerWithSecret();
        CommandActor actor = actorWithPermission(false);

        List<String> completions = manager.getTabCompleter().completeRootCommands(actor, "sec");

        assertFalse(completions.contains("secret"));
    }

    @Test
    void showsCommandsWithoutPermissionWhenAntiTabIsDisabled() {
        CommandManager manager = createManagerWithSecret();
        CommandManager.setAntiTabEnabled(false);
        CommandActor actor = actorWithPermission(false);

        List<String> completions = manager.getTabCompleter().completeRootCommands(actor, "sec");

        assertTrue(completions.contains("secret"));
    }

    @Test
    void bypassPermissionShowsFilteredCommands() {
        CommandManager manager = createManagerWithSecret();
        CommandActor actor = actorWithPermission(true);

        List<String> completions = manager.getTabCompleter().completeRootCommands(actor, "sec");

        assertTrue(completions.contains("secret"));
    }

    private CommandManager createManagerWithSecret() {
        Plugin plugin = null;
        CommandManager manager = new CommandManager(plugin);
        manager.getRootCommands().put("secret", new CommandNode("secret", plugin, "", "secret.use", null));
        manager.getRootCommands().put("open", new CommandNode("open", plugin, "", "", null));
        return manager;
    }

    private CommandActor actorWithPermission(boolean bypass) {
        return new CommandActor() {
            @Override
            public String getName() {
                return "tester";
            }

            @Override
            public boolean hasPermission(String permission) {
                return bypass && "xg7plugins.command.anti-tab-bypass".equals(permission);
            }

            @Override
            public boolean isOp() {
                return false;
            }

            @Override
            public void sendMessage(Text text) {
            }

            @Override
            @SuppressWarnings("unchecked")
            public <T> T getHandle() {
                return (T) this;
            }
        };
    }

}
