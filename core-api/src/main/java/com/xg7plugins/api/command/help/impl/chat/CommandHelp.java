package com.xg7plugins.api.command.help.impl.chat;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.text.Text;
import lombok.Getter;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Renders a paginated list of {@link CommandNode} entries as Adventure-backed {@link Text} lines.
 */
@Getter
public class CommandHelp implements HelpChatPage {

    public static final int PAGE_SIZE = 6;
    protected static final String DIVIDER = "&m-&9&m-&6&m------------------&e*&6&m------------------&9&m-&f&m-";

    private final CommandNode targetNode;
    private final List<CommandNode> commands;
    private final int page;
    private final int maxPage;
    private final String helpCommandPrefix;

    public CommandHelp(CommandNode targetNode, List<CommandNode> commands, int page, int maxPage) {
        this(targetNode, commands, page, maxPage, null);
    }

    public CommandHelp(CommandNode targetNode, List<CommandNode> commands, int page, int maxPage, String helpCommandPrefix) {
        this.targetNode = targetNode;
        this.commands = commands != null ? commands : Collections.emptyList();
        this.maxPage = Math.max(1, maxPage);
        this.page = Math.min(Math.max(1, page), this.maxPage);
        this.helpCommandPrefix = helpCommandPrefix;
    }

    @Override
    public List<Text> getComponents(CommandActor actor) {
        List<Text> components = new ArrayList<>();

        components.add(Text.format(DIVIDER));
        components.add(buildTitle());

        if (commands.isEmpty()) {
            components.add(Text.format(" "));
            components.add(Text.format("&7No commands available."));
        } else {
            for (CommandNode command : commands) {
                if (command == null) continue;
                addCommandEntry(components, command);
            }
        }

        if (maxPage > 1 && helpCommandPrefix != null && !helpCommandPrefix.isEmpty()) {
            components.add(Text.format(" "));
            components.add(buildPaginationLine());
        }

        components.add(Text.format(DIVIDER));
        return components;
    }

    protected Text buildTitle() {
        if (targetNode != null) {
            String path = escapeTags("/" + targetNode.getCommandPath().replace(".", " "));
            return Text.format("&eHelp &7for &b" + path + " &8(&b" + page + "&7/&b" + maxPage + "&8)");
        }
        return Text.format("&eCommands Help &8(&b" + page + "&7/&b" + maxPage + "&8)");
    }

    protected void addCommandEntry(List<Text> components, CommandNode command) {
        String baseCommand = "/" + command.getCommandPath().replace(".", " ");
        String fullSyntax = command.getFullSyntax();
        String description = (command.getDescription() == null || command.getDescription().isEmpty())
                ? "No description"
                : command.getDescription();
        String permission = (command.getPermission() == null || command.getPermission().isEmpty())
                ? "None"
                : command.getPermission();
        String aliases = command.getAliases().isEmpty()
                ? "None"
                : String.join(", ", command.getAliases());
        boolean hasSubcommands = !command.getPrimaryChildren().isEmpty();

        String escapedSuggest = escapeAttribute(baseCommand);
        String escapedBase = escapeTags(baseCommand);

        components.add(Text.format(" "));
        components.add(Text.format(
                "<click:suggest_command:'" + escapedSuggest + "'>"
                        + "<hover:show_text:'&7Click to suggest &b" + escapeAttribute(escapedBase) + "'>"
                        + "&8- &b" + escapedBase
                        + "</hover></click>"
        ));

        String details = "&7Description: &f" + escapeTags(description) + "\n"
                + "&7Syntax: &e" + escapeTags(fullSyntax) + "\n"
                + "&7Permission: &f" + escapeTags(permission) + "\n"
                + "&7Aliases: &f" + escapeTags(aliases) + "\n"
                + "&7Subcommands: &b" + hasSubcommands;

        components.add(Text.format(
                "<click:suggest_command:'" + escapedSuggest + "'>" + details + "</click>"
        ));
    }

    protected Text buildPaginationLine() {
        StringBuilder line = new StringBuilder();
        if (page > 1) {
            String prevCmd = escapeAttribute(helpCommandPrefix + " " + (page - 1));
            line.append("<click:run_command:'").append(prevCmd).append("'>")
                    .append("<hover:show_text:'&7Previous page'>&b« Prev</hover></click>");
        } else {
            line.append("&8« Prev");
        }

        line.append("  &7Page &b").append(page).append("&7/&b").append(maxPage).append("  ");

        if (page < maxPage) {
            String nextCmd = escapeAttribute(helpCommandPrefix + " " + (page + 1));
            line.append("<click:run_command:'").append(nextCmd).append("'>")
                    .append("<hover:show_text:'&7Next page'>&bNext »</hover></click>");
        } else {
            line.append("&8Next »");
        }

        return Text.format(line.toString());
    }

    @Override
    public String getId() {
        return "command_page-" + page;
    }

    protected static String escapeTags(String input) {
        if (input == null || input.isEmpty()) return "";
        return MiniMessage.miniMessage().escapeTags(input);
    }

    protected static String escapeAttribute(String input) {
        if (input == null || input.isEmpty()) return "";
        return input.replace("\\", "\\\\").replace("'", "\\'");
    }
}
