package com.xg7plugins.api.text.sender.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.text.sender.TextSender;

public class ChatSender implements TextSender {
    @Override
    public String getID() {
        return "CHAT";
    }

    @Override
    public void send(CommandActor actor, Text text) {
        if (text == null || text.getText() == null || text.getText().isEmpty()) return;
        actor.sendMessage(text);
    }
}
