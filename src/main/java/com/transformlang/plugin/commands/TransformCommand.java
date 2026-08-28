package com.transformlang.plugin.commands;

import com.transformlang.plugin.TransformLanguage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * /transform <ma_ngon_ngu>  -> dat ngon ngu ca nhan va BAT toan bo dich
 *                               (chat, GUI, scoreboard, title, boss bar, tab list)
 * /transform off             -> TAT toan bo dich
 * /transform                 -> xem trang thai hien tai
 */
public class TransformCommand implements CommandExecutor {

    private final TransformLanguage plugin;

    public TransformCommand(TransformLanguage plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.msg("player-only"));
            return true;
        }

        if (!player.hasPermission("transformlanguage.use")) {
            player.sendMessage(plugin.msg("no-permission"));
            return true;
        }

        if (args.length == 0) {
            boolean enabled = plugin.getPlayerLangManager().isAutoTranslateEnabled(player.getUniqueId(), false);
            String lang = plugin.getPlayerLangManager().getLanguage(player.getUniqueId(), "en");
            if (enabled) {
                player.sendMessage(plugin.msg("autotranslate-on", "%lang%", lang));
            } else {
                player.sendMessage(plugin.msg("usage-transform"));
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("off")) {
            plugin.getPlayerLangManager().setAutoTranslate(player.getUniqueId(), false);
            player.sendMessage(plugin.msg("autotranslate-off"));
            return true;
        }

        if (args.length != 1) {
            player.sendMessage(plugin.msg("usage-transform"));
            return true;
        }

        String lang = args[0].toLowerCase();
        plugin.getPlayerLangManager().setLanguage(player.getUniqueId(), lang);
        plugin.getPlayerLangManager().setAutoTranslate(player.getUniqueId(), true);

        player.sendMessage(plugin.msg("lang-set", "%lang%", lang));
        player.sendMessage(plugin.msg("autotranslate-on", "%lang%", lang));

        if (!plugin.isProtocolLibPresent()) {
            player.sendMessage(plugin.msg("no-protocollib-warning"));
        }
        return true;
    }
}
