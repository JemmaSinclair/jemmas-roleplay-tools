package live.irisyle.roleplaytools.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

class ChatFormatterTest {

    @Test
    void replacesPlaceholdersAndStripsTemplateColorCodes() {
        Component result =
                ChatFormatter.formatTemplate(
                        "&8[OOC] &7{name} &8({username}): &f{message}",
                        Map.of(
                                "name", "Aria Vance",
                                "username", "JemmaSinclair",
                                "message", "Hello everyone!"));

        assertEquals("[OOC] Aria Vance (JemmaSinclair): Hello everyone!", result.getString());
    }

    @Test
    void doesNotExpandColorCodesOrPlaceholdersInsidePlayerMessage() {
        Component result =
                ChatFormatter.formatTemplate(
                        "&f{name}: {message}",
                        Map.of("name", "Aria", "message", "&cFakeColor {name}"));

        assertEquals("Aria: &cFakeColor {name}", result.getString());
        assertTrue(result.getString().contains("&cFakeColor"));
    }

    @Test
    void formatsMeActionTemplate() {
        Component result =
                ChatFormatter.formatTemplate(
                        "&7* &f{name} &7{action}",
                        Map.of("name", "Rowan", "action", "raises a lantern"));

        assertEquals("* Rowan raises a lantern", result.getString());
    }
}
