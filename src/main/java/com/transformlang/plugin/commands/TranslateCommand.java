package com.transformlang.plugin.commands;

import com.transformlang.plugin.TransformLanguage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class TranslateCommand implements CommandExecutor {

    private final TransformLanguage plugin;

    public TranslateCommand(TransformLanguage plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("transformlanguage.use")) {
            sender.sendMessage(plugin.msg("no-permission"));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(plugin.msg("usage-translate"));
            return true;
        }

        String targetLang = args[0].toLowerCase();
        String text = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
        String sourceLang = plugin.getConfig().getString("default-source-language", "auto");

        sender.sendMessage(plugin.msg("translating"));

        plugin.getTranslationService().translateAsync(text, sourceLang, targetLang)
                .thenAccept(result -> {
                    if (result == null) {
                        sender.sendMessage(plugin.msg("error"));
                        return;
                    }
                    String out = plugin.msg("translate-result")
                            .replace("%from%", sourceLang)
                            .replace("%to%", targetLang)
                            .replace("%text%", result);
                    sender.sendMessage(out);
                });

        return true;
    }
}
