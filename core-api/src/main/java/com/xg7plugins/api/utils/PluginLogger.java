package com.xg7plugins.api.utils;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.ColorParser;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

@RequiredArgsConstructor
public class PluginLogger {

    @Setter
    private boolean loggingEnabled = true;

    private final Plugin plugin;
    private final Logger logger;
    private Predicate<String> channelFilter = channel -> loggingEnabled;

    public void setChannelFilter(Predicate<String> filter) {
        this.channelFilter = filter != null ? filter : channelFilter;
    }

    public void log(String message) {
        logger.info(ColorParser.parseAnsi("§8[§r" + plugin.getPrefix() + "§8]§r " + message));
    }

    public void info(String channel, String message) {
        if (!loggingEnabled || !channelFilter.test(channel)) return;
        logger.info(ColorParser.parseAnsi("§8[§r" + plugin.getPrefix() + " §bINFO§8/§7" + channel + "§8]§r " + message));
    }

    public void warn(String channel, String message) {
        if (!loggingEnabled || !channelFilter.test(channel)) return;
        logger.warning(ColorParser.parseAnsi("§8[§r" + plugin.getPrefix() + " §eWARNING§8/§7" + channel + "§8]§e " + message));
    }

    public void severe(String message) {
        logger.severe(ColorParser.parseAnsi("§8[§r" + plugin.getPrefix() + " §cERROR§8]§c " + message));
    }

    public void severe(String message, Throwable throwable) {
        logger.log(Level.SEVERE, ColorParser.parseAnsi("§8[§r" + plugin.getPrefix() + " §cERROR§8]§c " + message), throwable);
    }


}
