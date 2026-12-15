package com.xg7plugins;

import com.xg7plugins.api.plugin.PluginDescription;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class SevenCoreDescription implements PluginDescription {
    @Override
    public String name() {
        return "SevenCore";
    }

    @Override
    public String defaultPrefix() {
        return "7Core";
    }

    @Override
    public String description() {
        return "A core for all XG7Plugins, providing essential features and utilities.";
    }

    @Override
    public int metricsId() {
        return -1;
    }

    @Override
    public String mainCommandName() {
        return "7core";
    }

    @Override
    public List<String> mainCommandAliases() {
        return Collections.singletonList("core");
    }

    @Override
    public String[] asciiArt() {
        return new String[]{
                "§3  ______  §9_____               §1 ",
                "§3 |____  |§9/ ____|              §1 ",
                "§3     / /§9| |     ___  _ __ ___ §1 ",
                "§3    / / §9| |    / _ \\| '__/ _ \\§1 ",
                "§3   / /  §9| |___| (_) | | |  __/§1 ",
                "§3  /_/   §9 \\_____\\___/|_|  \\___|§1 "
        };
    }

    @Override
    public Set<Collaborator> collaborators() {
        return Collections.emptySet();
    }

    @Override
    public Set<BetaTester> betaTesters() {
        return Collections.emptySet();
    }
}
