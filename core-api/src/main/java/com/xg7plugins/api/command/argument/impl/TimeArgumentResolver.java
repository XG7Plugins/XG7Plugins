package com.xg7plugins.api.command.argument.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.argument.ArgumentParseException;
import com.xg7plugins.api.command.argument.ArgumentResolver;
import com.xg7plugins.api.utils.time.Time;
import com.xg7plugins.api.utils.time.TimeParser;

public class TimeArgumentResolver implements ArgumentResolver<Time> {
    @Override
    public Time resolve(CommandActor actor, String input) throws ArgumentParseException {
        return TimeParser.convertToTime(input);
    }
}
