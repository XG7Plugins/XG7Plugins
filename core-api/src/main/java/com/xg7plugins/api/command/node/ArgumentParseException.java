package com.xg7plugins.api.command.node;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class ArgumentParseException extends Exception {
    private final String arg;
}
