package dev.pewienkot.powerDrills.registry;

import dev.pewienkot.powerDrills.messages.Message;
import dev.pewienkot.powerDrills.util.ColorfulException;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * Thrown when an entry of <code>config.yml</code> [ex. an upgrade] cannot be parsed.
 * Carries a colorful {@link Message}, which is printed to the console
 */
public class ParsingException extends ColorfulException {

    public ParsingException(Message message, TagResolver... placeholders) {
        super(message, placeholders);
    }

}
