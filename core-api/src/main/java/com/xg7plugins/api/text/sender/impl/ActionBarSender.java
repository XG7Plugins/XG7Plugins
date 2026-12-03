package com.xg7plugins.api.text.sender.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.text.sender.TextSender;

public class ActionBarSender implements TextSender {

    @Override
    public String getID() {
        return "ACTIONBAR";
    }

    @Override
    public void send(CommandActor actor, Text text) {
        if (!actor.isPlayer()) {
            actor.sendMessage(text);
            return;
        }
        PlatformPlayer player = actor.asPlayer();
        player.sendActionBar(text);
    }

}
