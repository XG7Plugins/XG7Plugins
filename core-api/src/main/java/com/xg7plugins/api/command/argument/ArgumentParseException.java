package com.xg7plugins.api.command.argument;

import com.xg7plugins.api.command.CommandState;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class ArgumentParseException extends Exception {
    private final String arg;
    private final CommandState commandState;
}
