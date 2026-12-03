package com.xg7plugins.api.text;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.processor.TextProcessor;
import com.xg7plugins.api.text.sender.SenderTag;
import com.xg7plugins.api.text.sender.TextSenderDeserializer;
import com.xg7plugins.api.utils.Pair;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.*;

@Getter
public class Text {

    @Setter
    private String text;
    private SenderTag senderTag;

    /**
     * Creates a new Text instance from a string.
     * Extracts the text sender and translates color codes.
     *
     * @param text The raw text to process
     */
    public Text(String text) {
        Pair<SenderTag, String> extracted = TextSenderDeserializer.extractSenderTag(text);

        this.senderTag = extracted.getFirst();
        this.text = ColorParser.normalize(extracted.getSecond());
    }

    public Text(Component component) {
        this(MiniMessage.miniMessage().serialize(component));
    }

    /**
     * Processes the text specifically for a player, including
     * - Condition processing
     * - PlaceholderAPI placeholders if available
     *
     * @return This Text instance for chaining
     */
    public Text processFor(Plugin plugin, CommandActor actor) {
        if (this.text == null || this.text.isEmpty()) return this;

        for (TextProcessor processor : CorePlugin.get().getPlatform().getTextProvider().getTextProcessors()) {
            this.text = processor.process(plugin, this.text, actor);
            if (this.text == null || this.text.isEmpty()) break;
        }
        return this;
    }

    /**
     * Processes the text specifically for a player, including
     * - Condition processing
     * - PlaceholderAPI placeholders if available
     *
     * @return This Text instance for chaining
     */
    public Text processFor(Plugin plugin) {
        return processFor(plugin, null);
    }

    /**
     * Sets the text sender for this text instance
     *
     * @param tag The SenderTag to use
     * @return This Text instance for chaining
     */
    public Text setSenderTag(SenderTag tag) {
        this.senderTag = tag;
        return this;
    }

    /**
     * Replaces a single placeholder in the text with color translation
     * @param placeholder Placeholder to replace (without % symbols)
     * @param replacement Replacement text
     * @return This Text instance for chaining
     */
    public Text replace(String placeholder, String replacement) {
        this.text = this.text.replace("%" + placeholder + "%", replacement);
        return this;
    }

    /**
     * Replaces a literal string in the text without adding % symbols
     *
     * @param s           The string to replace
     * @param replacement The replacement text
     * @return This Text instance for chaining
     */
    public Text replaceLiteral(String s, String replacement) {
        this.text = this.text.replace(s, replacement);
        return this;
    }

    /**
     * Replaces multiple placeholders in the text
     *
     * @param replacements Array of Pair<placeholder, replacement>
     * @return This Text instance for chaining
     */
    @SafeVarargs
    public final Text replaceAll(Pair<String, String>... replacements) {
        if (replacements == null) return this;
        Arrays.stream(replacements).forEach(replacement -> this.text = this.text.replace("%" + replacement.getFirst() + "%", replacement.getSecond()));
        return this;
    }

    /**
     * Replaces multiple placeholders in the text
     *
     * @param replacements List of Pair<placeholder, replacement>
     * @return This Text instance for chaining
     */
    public final Text replaceAll(Collection<Pair<String,String>> replacements) {
        if (replacements == null) return this;
        replacements.forEach(replacement -> this.text = this.text.replace("%" + replacement.getFirst() + "%", replacement.getSecond()));
        return this;
    }

    public final Text centralize(TextWidthCalculator.PixelsSize size) {
        //TODO
        return null;
    }

    /**
     * Centralizes the text based on a custom pixel size
     *
     * @param size The pixel width for centralization
     * @return A new Text instance with centralized text
     */
    public final Text centralize(int size) {
        //TODO
        return null;
    }

    /**
     *  Appends text to the start or end of the current text
     */
    public final Text appendStart(String s) {
        this.text = s + this.text;
        return this;
    }

    /**
     *  Appends text to the end of the current text
     */
    public final Text append(String s) {
        this.text = this.text + s;
        return this;
    }

    /**
     *  Appends text to the start or end of the current text
     */
    public final Text appendStart(Text text) {
        this.text = text.getText() + this.text;
        return this;
    }

    /**
     *  Appends text to the end of the current text
     */
    public final Text append(Text text) {
        this.text = this.text + text.getText();
        return this;
    }

    /**
     * Splits the text into multiple Text instances based on the given regex
     *
     * @param regex The regex to split the text
     * @return List of Text instances after splitting
     */
    public List<Text> split(String regex) {

        List<Text> texts = new ArrayList<>();

        String[] split = this.text.split(regex);

        for (String s : split) {
            texts.add(new Text(s));
        }

        return texts;
    }

    public boolean isEmpty() {
        return this.text == null || this.text.isEmpty();
    }

    public Text remove(String placeholder) {
        this.text = this.text.replace(placeholder, "");
        return this;
    }

    /**
     * Gets the raw unformatted text string
     *
     * @return The raw text without any processing
     */
    public String getTextRaw() {
        return this.text;
    }

    public String getText() {
        if (this.text == null || this.text.isEmpty()) return "";
        return CorePlugin.get().getPlatform().getTextProvider().getSerializer().toLegacy(this.text);
    }

    public String getPlainText() {
        if (this.text == null || this.text.isEmpty()) return "";
        return CorePlugin.get().getPlatform().getTextProvider().getSerializer().strip(this.text);
    }

    public Component getComponent() {
        if (this.text == null || this.text.isEmpty()) return Component.empty();
        return MiniMessage.miniMessage().deserialize(this.text);
    }

    public void send(Plugin plugin, CommandActor actor) {
        if (this.text == null || this.text.isEmpty()) return;

        processFor(plugin, actor);

        TextProvider textProvider = CorePlugin.get().getPlatform().getTextProvider();

        if (this.senderTag == null || !textProvider.isAValidTag(this.senderTag)) {
            textProvider.getSender("CHAT").send(actor, this);
            return;
        }
        textProvider.getSender(this.senderTag.getName()).send(actor, this);
    }

    public void send(CommandActor actor) {
        send(null, actor);
    }

    public void send(Plugin plugin, Object player) {
        send(plugin, CorePlugin.get().getPlatform().getPlayer(player));
    }

    public void send(Object player) {
        send(null, player);
    }

    public static void send(Plugin plugin, CommandActor actor, String text) {
        new Text(text).send(plugin, actor);
    }
    public static void send(Plugin plugin, Object player, String text) {
        new Text(text).send(plugin, player);
    }



    /**
     * Creates a new Text instance with formatted text
     *
     * @param text The text to format
     * @return A new Text instance
     */
    public static Text format(String text) {
        return new Text(text);
    }

    public static Text format(Component component) {
        return new Text(component);
    }

    @Override
    public String toString() {
        return text;
    }

}
