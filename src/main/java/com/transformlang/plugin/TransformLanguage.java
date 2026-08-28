package com.transformlang.plugin;

import com.transformlang.plugin.commands.TransformCommand;
import com.transformlang.plugin.commands.TranslateCommand;
import com.transformlang.plugin.listeners.ChatListener;
import com.transformlang.plugin.packets.ServerPacketTranslator;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class TransformLanguage extends JavaPlugin {

    private static TransformLanguage instance;

    private TranslationService translationService;
    private PlayerLangManager playerLangManager;
    private ServerPacketTranslator serverPacketTranslator;
    private boolean protocolLibPresent;

    @Override
    public void onEnable() {
        instance = this;

        // Tao config.yml mac dinh neu chua ton tai
        saveDefaultConfig();
        FileConfiguration config = getConfig();

        // Khoi tao cac thanh phan chinh
        this.translationService = new TranslationService(this, config);
        this.playerLangManager = new PlayerLangManager(this);
        this.playerLangManager.load();

        // Dang ky lenh
        getCommand("translate").setExecutor(new TranslateCommand(this));
        getCommand("transform").setExecutor(new TransformCommand(this));

        // Dang ky listener chat de tu dong dich (ap dung khi khong co ProtocolLib
        // hoac lam lop du phong cho cac plugin gui chat qua duong khac)
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);

        // Kiem tra ProtocolLib de kich hoat dich toan bo packet (GUI, scoreboard,
        // title, boss bar, tab list...). Neu khong co, plugin van hoat dong binh
        // thuong nhung chi dich duoc chat.
        this.protocolLibPresent = getServer().getPluginManager().getPlugin("ProtocolLib") != null;
        if (protocolLibPresent) {
            this.serverPacketTranslator = new ServerPacketTranslator(this);
            this.serverPacketTranslator.register();
            getLogger().info("Da phat hien ProtocolLib -> dich duoc ca GUI/scoreboard/title/boss bar/tab list.");
        } else {
            getLogger().warning("Khong tim thay ProtocolLib -> chi dich duoc chat. " +
                    "Cai ProtocolLib va khoi dong lai server de dich toan bo tinh nang.");
        }

        getLogger().info("TransformLanguage da duoc kich hoat! (Paper 1.21.4)");
    }

    @Override
    public void onDisable() {
        if (playerLangManager != null) {
            playerLangManager.save();
        }
        if (translationService != null) {
            translationService.shutdown();
        }
        getLogger().info("TransformLanguage da tat.");
    }

    public static TransformLanguage getInstance() {
        return instance;
    }

    public TranslationService getTranslationService() {
        return translationService;
    }

    public PlayerLangManager getPlayerLangManager() {
        return playerLangManager;
    }

    public boolean isProtocolLibPresent() {
        return protocolLibPresent;
    }

    /** Lay chuoi message tu config va thay the mau sac '&' */
    public String msg(String path) {
        String prefix = getConfig().getString("messages.prefix", "");
        String raw = getConfig().getString("messages." + path, path);
        return colorize(prefix + raw);
    }

    public String msg(String path, String placeholder, String value) {
        return msg(path).replace(placeholder, value);
    }

    public static String colorize(String text) {
        return org.bukkit.ChatColor.translateAlternateColorCodes('&', text);
    }
}
