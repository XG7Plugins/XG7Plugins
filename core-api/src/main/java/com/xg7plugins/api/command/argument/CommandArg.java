package com.xg7plugins.api.command.argument;

import lombok.Value;

import java.util.Collection;

@Value
public class CommandArg {
    String id;
    Class<?> type;
    boolean required;
    boolean greedy;
    String suggestionProviderID;
    Collection<String> suggestions;
}