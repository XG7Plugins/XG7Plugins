package com.xg7plugins.api.command.help.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.help.HelpRenderer;
import com.xg7plugins.api.command.node.CommandNode;

public class ChatHelpSender implements HelpRenderer {

    @Override
    public String getID() {
        return "chat";
    }

    @Override
    public int getPriority() {
        return Integer.MAX_VALUE;
    }

    @Override
    public void render(CommandActor actor, CommandNode node, int page) {

    }
}
