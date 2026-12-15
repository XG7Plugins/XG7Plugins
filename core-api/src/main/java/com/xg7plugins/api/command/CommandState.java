package com.xg7plugins.api.command;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.utils.Pair;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents the state of a command execution, indicating success or specific error conditions.
 */
@Getter
@AllArgsConstructor
public class CommandState {

    // Predefined CommandState instances for common scenarios

    public static final CommandState FINE = new CommandState(false, null, "fine", null, null);
    public static final CommandState PENDING = new CommandState(false, null, "pending", null, null);
    public static final CommandState ERROR = new CommandState(true, null, "internal-error", "An internal error occurred while executing this command.", null);

    public static final CommandState NOT_A_PLAYER = error("not-a-player", "You must be a player to execute this command!");
    public static final CommandState IS_A_PLAYER = error("is-a-player", "Player cannot execute this command!");
    public static final CommandState NO_PERMISSION = error("no-permission", "You don't have permission to execute this command!");
    public static final CommandState PLAYER_NOT_FOUND = error("player-not-found", "This target player wasn't found!");
    public static final CommandState NOT_ONLINE = error("not-online", "This target player isn't online!");
    public static final CommandState COMMAND_NOT_FOUND = error("command-not-found", "Command not found!");

    private final boolean error;
    private final Plugin origin;
    private final String statusCode;
    private final String defaultMessage;
    private final Pair<String, String>[] additionalReplacements;

    public void send(CommandActor actor) {
        Text.format("[[cmd:" + statusCode + "|" + (defaultMessage == null ? "" : defaultMessage) + "]]")
                .processFor(origin, actor)
                .replaceAll(additionalReplacements)
                .send(actor);
    }

    /**
     * Creates a CommandState representing a successful command execution.
     * @return A CommandState indicating success.
     */
    public static CommandState fine() {
        return CommandState.FINE;
    }

    @SafeVarargs
    public static CommandState fine(Plugin origin, String statusCode, String defaultMessage, Pair<String, String>... additionalReplacements) {
        return new CommandState(false, origin, statusCode, defaultMessage, additionalReplacements);
    }

    @SafeVarargs
    public static CommandState fine(Plugin origin, String statusCode, Pair<String, String>... additionalReplacements) {
        return fine(origin, statusCode, null, additionalReplacements);
    }

    @SafeVarargs
    public static CommandState fine(String statusCode, String defaultMessage, Pair<String, String>... additionalReplacements) {
        return fine(null, statusCode, defaultMessage, additionalReplacements);
    }

    @SafeVarargs
    public static CommandState fine(String statusCode, Pair<String, String>... additionalReplacements) {
        return fine(null, statusCode, null, additionalReplacements);
    }

    @SafeVarargs
    public static CommandState error(Plugin origin, String statusCode, String defaultMessage, Pair<String, String>... additionalReplacements) {
        return new CommandState(true, origin, statusCode, defaultMessage, additionalReplacements);
    }

    @SafeVarargs
    public static CommandState error(Plugin origin, String statusCode, Pair<String, String>... additionalReplacements) {
        return error(origin, statusCode, null, additionalReplacements);
    }

    @SafeVarargs
    public static CommandState error(String code, String defaultMessage, Pair<String, String>... additionalReplacements) {
        return error(null, code, defaultMessage, additionalReplacements);
    }

    @SafeVarargs
    public static CommandState error(String code, Pair<String, String>... additionalReplacements) {
        return error(null, code, null, additionalReplacements);
    }

    /**
     * Creates a CommandState representing a syntax error with the specified syntax.
     * @param syntax The correct syntax for the command.
     * @return A CommandState indicating a syntax error.
     */
    public static CommandState syntaxError(String syntax) {
        return error("syntax-error", "You are using the command incorrectly! The right way is %syntax%",
                Pair.of("syntax", syntax));
    }

    /**
     * Creates a CommandState representing a type error with the specified type.
     * @param type The expected type.
     * @return A CommandState indicating a type error.
     */
    public static CommandState typeError(String input, String type) {
        return error("type-error", "Invalid value %input%! Expected type: %type%",
                Pair.of("input", input), Pair.of("type", type));
    }

    @Override
    public String toString() {
        return statusCode;
    }


}