package com.doommod;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

/** Kleine Helfer für farbige Texte im Tech-Stil. */
final class Txt {
    private Txt() {}

    static Component c(String text, String hex, boolean bold) {
        TextColor color = TextColor.fromHexString(hex);
        Component component = Component.text(text).decoration(TextDecoration.ITALIC, false);
        if (color != null) {
            component = component.color(color);
        }
        return component.decoration(TextDecoration.BOLD, bold);
    }

    static Component prefixed(String message) {
        return Component.text()
                .append(c("[DOOM] ", "#00E5FF", true))
                .append(c(message, "#BFEFFF", false))
                .build();
    }
}
