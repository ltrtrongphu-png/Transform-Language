package com.transformlang.plugin.listeners;

import com.transformlang.plugin.TransformLanguage;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Khi mot nguoi choi chat, plugin se dich noi dung sang ngon ngu ca nhan
 * cua tung nguoi xem dang bat che do /autotranslate on, va hien thi them
 * dong dich phia duoi tin nhan goc.
 */
public class ChatListener implements Listener {

    private final TransformLanguage plugin;

    public ChatListener(TransformLanguage plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onChat(AsyncChatEvent event) {
        int minLength = plugin.getConfig().getInt("auto-translate.min-message-length", 2);
        boolean showOriginal = plugin.getConfig().getBoolean("auto-translate.show-original-message", true);
        String sourceLang = plugin.getConfig().getString("default-source-language", "auto");

        String plainMessage = PlainTextComponentSerializer.plainText().serialize(event.message());
        if (plainMessage.trim().length() < minLength) {
            return; // tin nhan qua ngan, bo qua de tiet kiem request API
        }

        // Xac dinh cac ngon ngu dich can thiet, dua tren nguoi xem dang bat auto-translate
        Map<String, String> translationsByLang = new HashMap<>();
        for (Audience viewer : event.viewers()) {
            if (!(viewer instanceof Player p)) continue;
            UUID uuid = p.getUniqueId();
            boolean enabled = plugin.getPlayerLangManager()
                    .isAutoTranslateEnabled(uuid, plugin.getConfig().getBoolean("auto-translate.enabled-by-default", false));
            if (!enabled) continue;

            String lang = plugin.getPlayerLangManager().getLanguage(uuid, "en");
            translationsByLang.computeIfAbsent(lang, l ->
                    plugin.getTranslationService().translateBlocking(plainMessage, sourceLang, l));
        }

        if (translationsByLang.isEmpty()) {
            return; // khong co ai can dich, giu nguyen hanh vi chat mac dinh
        }

        Component originalMessage = event.message();

        event.renderer(new ChatRenderer() {
            @Override
            public Component render(Player source, Component sourceDisplayName, Component message, Audience viewer) {
                Component base = Component.text("<")
                        .append(sourceDisplayName)
                        .append(Component.text("> "))
                        .append(showOriginal ? originalMessage : Component.empty());

                if (viewer instanceof Player viewerPlayer) {
                    UUID uuid = viewerPlayer.getUniqueId();
                    boolean enabled = plugin.getPlayerLangManager()
                            .isAutoTranslateEnabled(uuid, plugin.getConfig().getBoolean("auto-translate.enabled-by-default", false));
                    if (enabled) {
                        String lang = plugin.getPlayerLangManager().getLanguage(uuid, "en");
                        String translated = translationsByLang.get(lang);
                        if (translated != null && !translated.isBlank()) {
                            Component translatedLine = Component.text(
                                    (showOriginal ? "\n  " : "") + "» " + translated)
                                    .color(net.kyori.adventure.text.format.NamedTextColor.GRAY);
                            return base.append(translatedLine);
                        }
                    }
                }
                return base;
            }
        });
    }
}
