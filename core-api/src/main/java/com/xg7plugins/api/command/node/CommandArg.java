package com.xg7plugins.api.command.node;

import lombok.Data;

@Data
public class CommandArg {
    private final String name;
    private final boolean required;
    private final Class<?> type;
    private final boolean greedy;
}