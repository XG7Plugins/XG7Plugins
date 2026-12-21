package com.xg7plugins.api.command.help;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.help.impl.ChatHelpSender;
import com.xg7plugins.api.command.help.impl.chat.CommandHelp;
import com.xg7plugins.api.command.help.impl.chat.HelpChatPage;
import com.xg7plugins.api.command.node.CommandMethod;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.text.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatHelpSenderTest {

    private static CommandMethod methodWithSyntax(String rawSyntax) {
        return new CommandMethod(null, null, rawSyntax);
    }

    @Test
    void commandHelpBuildsAdventureTextWithClickSuggest() {
        CommandNode root = new CommandNode("testcmd", null, "Root test command", "", null);
        CommandNode give = new CommandNode("give", null, "Give items", "xg7plugins.test.give", null);
        give.addAliases("g");
        give.addMethod(methodWithSyntax("<player> <amount> [reason]"));
        root.addChild(give);

        CommandHelp help = new CommandHelp(root, Collections.singletonList(give), 1, 1);
        List<Text> lines = help.getComponents(null);

        assertEquals("command_page-1", help.getId());
        assertEquals(6, lines.size());

        String titlePlain = PlainTextComponentSerializer.plainText().serialize(
                lines.get(1).getComponent()
        );
        assertEquals("Help for /testcmd (1/1)", titlePlain);

        Component commandHeader = lines.get(3).getComponent();
        assertNotNull(commandHeader.clickEvent());
        assertEquals(ClickEvent.Action.SUGGEST_COMMAND, commandHeader.clickEvent().action());
        assertEquals("/testcmd give", commandHeader.clickEvent().value());

        Component details = lines.get(4).getComponent();
        assertNotNull(details.clickEvent());
        assertEquals(ClickEvent.Action.SUGGEST_COMMAND, details.clickEvent().action());
        assertEquals("/testcmd give", details.clickEvent().value());

        String plainDetails = PlainTextComponentSerializer.plainText().serialize(details);
        assertTrue(plainDetails.contains("Description: Give items"));
        assertTrue(plainDetails.contains("Syntax: /testcmd give <player> <amount> [reason]"));
        assertTrue(plainDetails.contains("Permission: xg7plugins.test.give"));
        assertTrue(plainDetails.contains("Aliases: g"));
        assertTrue(plainDetails.contains("Subcommands: false"));
    }

    @Test
    void commandHelpIncludesPaginationLinksWhenMultiplePagesExist() {
        CommandNode root = new CommandNode("7core", null, "Main", "", null);
        List<CommandNode> pageCommands = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            CommandNode sub = new CommandNode("cmd" + i, null, "Desc " + i, "", null);
            root.addChild(sub);
            pageCommands.add(sub);
        }

        CommandHelp page2 = new CommandHelp(root, pageCommands, 2, 3, "/7core help");
        List<Text> lines = page2.getComponents(null);

        Component pagination = lines.get(lines.size() - 2).getComponent();
        String plain = PlainTextComponentSerializer.plainText().serialize(pagination);
        assertTrue(plain.contains("Prev"));
        assertTrue(plain.contains("Page 2/3"));
        assertTrue(plain.contains("Next"));
    }

    @Test
    void chatHelpSenderRegistersAndRetrievesPagesAndExposesMetadata() {
        ChatHelpSender sender = new ChatHelpSender();
        assertEquals("chat", sender.getID());
        assertEquals(Integer.MAX_VALUE, sender.getPriority());

        HelpChatPage customIndex = new HelpChatPage() {
            @Override
            public List<Text> getComponents(CommandActor actor) {
                return Collections.singletonList(Text.format("&eCommands Help"));
            }

            @Override
            public String getId() {
                return "index";
            }
        };

        sender.registerPage(customIndex);
        assertEquals(customIndex, sender.getPage("index"));
    }
}
