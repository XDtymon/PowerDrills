package dev.pewienkot.powerDrills.messages;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;

/** Single Message, used to communicate with Users */
public class Message {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private final String raw;

    private final TagResolver prefix;

    // ========== INITIALIZATION
    /**
     * Message initialization
     * @param raw Message saved in {@link String}
     * @param prefix Plugin's prefix resolver
     */
    public Message(String raw, TagResolver prefix) {
        this.raw = raw;
        this.prefix = prefix;
    }

    /**
     * Used to apply {@link TagResolver}s to your message,
     * This action changes the {@link Message} into {@link Parsed}
     */
    public Parsed message(TagResolver... resolvers) {
        Component component = MINI.deserialize(
                raw, TagResolver.resolver(prefix, TagResolver.resolver(resolvers))
        ).decoration(TextDecoration.ITALIC, false);
        return new Parsed(component);
    }

    /**
     * Fast switch from {@link Message} to {@link Component}, skipping {@link Parsed}
     * @return Message's {@link Component}
     */
    public Component component(TagResolver... resolvers) {
        return message(resolvers).component;
    }

    /**
     * @return Raw {@link Message}'s {@link String}
     */
    public String raw() {
        return raw;
    }

    /**
     * Parsed message, with resolvers [placeholders] ready
     */
    public record Parsed(Component component) {

        /**
         * Sends the message to Players, Console and other...
         */
        public void send(Audience audience) {
            audience.sendMessage(component);
        }

        /**
         * Sends the message as actionbar, should be used only with {@link org.bukkit.entity.Player}s
         */
        public void actionbar(Audience audience) {
            audience.sendActionBar(component);
        }

        /**
         * Sends the message to the {@link Bukkit#getConsoleSender()} [Console]
         */
        public void console() {
            Bukkit.getConsoleSender().sendMessage(component);
        }

    }
}