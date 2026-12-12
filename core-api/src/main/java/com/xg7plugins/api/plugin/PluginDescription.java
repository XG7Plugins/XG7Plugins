package com.xg7plugins.api.plugin;

import lombok.Value;

import java.util.Set;

public interface PluginDescription {

    String name();
    String defaultPrefix();
    String description();
    int metricsId();

    String mainCommandName();
    String[] commandPrefixes();

    String[] asciiArt();

    Set<Collaborator> collaborators();
    Set<BetaTester> betaTesters();

    @Value(staticConstructor = "of")
    class Collaborator {
        String uuid;
        String name;
        String role;
    }

    @Value(staticConstructor = "of")
    class BetaTester {
        String uuid;
        String name;
    }
}
