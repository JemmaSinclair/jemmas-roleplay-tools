package live.irisyle.roleplaytools.chat;

import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Formats configurable roleplay chat templates and {@code &}-prefixed color codes into styled
 * Minecraft {@link Component} instances.
 *
 * <p>Player-supplied values (such as {@code {message}}, {@code {action}}, or {@code {name}}) are
 * inserted as plain literal text so players cannot inject color codes or spoof placeholders inside
 * their own messages.
 */
public final class ChatFormatter {

    private ChatFormatter() {
        // Utility class
    }

    /**
     * Parses a template string containing {@code &} formatting codes (e.g. {@code &7}, {@code &o})
     * and placeholder tokens (e.g. {@code {name}}, {@code {message}}).
     *
     * @param template configured format string
     * @param placeholders map of placeholder names (without braces) to raw player text
     * @return a styled Minecraft chat component
     */
    public static MutableComponent formatTemplate(
            String template, Map<String, String> placeholders) {
        MutableComponent root = Component.empty();
        if (template == null || template.isEmpty()) {
            return root;
        }

        Style activeStyle = Style.EMPTY;
        StringBuilder buffer = new StringBuilder();
        int i = 0;
        int length = template.length();

        while (i < length) {
            char c = template.charAt(i);

            // Handle & color / style codes inside the template
            if (c == '&' && i + 1 < length) {
                ChatFormatting formatting = ChatFormatting.getByCode(template.charAt(i + 1));
                if (formatting != null) {
                    flushBuffer(root, buffer, activeStyle);
                    activeStyle = applyFormatting(activeStyle, formatting);
                    i += 2;
                    continue;
                }
            }

            // Handle {placeholder} tokens
            if (c == '{') {
                int close = template.indexOf('}', i + 1);
                if (close > i + 1) {
                    String key = template.substring(i + 1, close);
                    if (placeholders != null && placeholders.containsKey(key)) {
                        flushBuffer(root, buffer, activeStyle);
                        String value = placeholders.get(key);
                        if (value != null && !value.isEmpty()) {
                            root.append(Component.literal(value).setStyle(activeStyle));
                        }
                        i = close + 1;
                        continue;
                    }
                }
            }

            buffer.append(c);
            i++;
        }

        flushBuffer(root, buffer, activeStyle);
        return root;
    }

    /**
     * Parses a configured string containing {@code &} color/style codes without any placeholders.
     */
    public static MutableComponent parseStyledText(String text) {
        return formatTemplate(text, Map.of());
    }

    private static void flushBuffer(MutableComponent root, StringBuilder buffer, Style style) {
        if (!buffer.isEmpty()) {
            root.append(Component.literal(buffer.toString()).setStyle(style));
            buffer.setLength(0);
        }
    }

    private static Style applyFormatting(Style current, ChatFormatting formatting) {
        if (formatting == ChatFormatting.RESET) {
            return Style.EMPTY;
        }
        if (formatting.isColor()) {
            return Style.EMPTY.withColor(formatting);
        }
        return current.applyFormat(formatting);
    }
}
