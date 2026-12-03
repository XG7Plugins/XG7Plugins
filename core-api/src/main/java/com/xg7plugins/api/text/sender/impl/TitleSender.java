package com.xg7plugins.api.text.sender.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.text.sender.SenderTag;
import com.xg7plugins.api.text.sender.TextSender;

public class TitleSender implements TextSender {

    @Override
    public String getID() {
        return "TITLE";
    }

    @Override
    public void send(CommandActor actor, Text text) {
        if (!actor.isPlayer()) return;
        PlatformPlayer player = actor.asPlayer();

        SenderTag tag = text.getSenderTag();

        String[] titleParts = text.getText().split(" <subtitle> ", 2);

        int fadeIn = 0;
        int stay = 70;
        int fadeOut = 20;

        switch (tag.getArgs().length) {
            case 3:
                fadeIn = tag.getIntArg(0, 0);
                stay = tag.getIntArg(1, 70);
                fadeOut = tag.getIntArg(2, 20);
                break;
            case 2:
                fadeIn = tag.getIntArg(0, 0);
                fadeOut = tag.getIntArg(1, 20);
                break;
            case 1:
                stay = tag.getIntArg(0, 70);
        }

        player.sendTitle(Text.format(titleParts[0]),
                titleParts.length > 1 ? Text.format(titleParts[1]) : null,
                fadeIn,
                stay,
                fadeOut);
    }

}
