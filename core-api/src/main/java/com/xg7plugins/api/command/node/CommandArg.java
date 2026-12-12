package com.xg7plugins.api.command.node;

import lombok.Data;

import java.util.Collection;

@Data
public class CommandArg {
    private final String id;
    private final Class<?> type;
    private final boolean required;
    private final boolean greedy;
    private final String suggestionProviderID;
    private final Collection<String> suggestions;
}