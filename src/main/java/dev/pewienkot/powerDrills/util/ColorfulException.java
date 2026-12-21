package dev.pewienkot.powerDrills.util;

import dev.pewienkot.powerDrills.PowerDrills;
import dev.pewienkot.powerDrills.messages.Message;
import dev.pewienkot.powerDrills.messages.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.function.Function;

/**
 * ColorfulException is used for displaying the exception in colorful {@link Component}s
 * Used ex. in parsing of items
 */
public abstract class ColorfulException extends Exception {

  private final transient Message message;
  private final transient TagResolver placeholders;

  public ColorfulException(Message message, TagResolver... placeholders) {
    super(null, null, false, false);
    this.message = message;
    this.placeholders = TagResolver.resolver(placeholders);
  }

  public ColorfulException(PowerDrills plugin, Function<Messages, Message> factory, TagResolver... placeholders) {
    this(factory.apply(plugin.messages()), placeholders);
  }

  public Component component() {
    return message.message(placeholders).component();
  }

  @Override
  public String getMessage() {
    return LegacyComponentSerializer.legacySection().serialize(component());
  }

}
