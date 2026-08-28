package com.transformlang.plugin;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Luu ngon ngu ca nhan va trang thai bat/tat tu dong dich cho tung nguoi choi.
 * Du lieu duoc luu trong playerdata.yml.
 */
public class PlayerLangManager {

    private final TransformLanguage plugin;
    private final File file;
    private YamlConfiguration data;

    private final Map<UUID, String> playerLang = new HashMap<>();
    private final Map<UUID, Boolean> autoTranslateEnabled = new HashMap<>();

    public PlayerLangManager(TransformLanguage plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "playerdata.yml");
    }

    public void load() {
        if (!file.exists()) {
            plugin.getDataFolder().mkdirs();
        }
        data = YamlConfiguration.loadConfiguration(file);

        for (String key : data.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                String lang = data.getString(key + ".lang");
                boolean auto = data.getBoolean(key + ".auto", false);
                if (lang != null) {
                    playerLang.put(uuid, lang);
                }
                autoTranslateEnabled.put(uuid, auto);
            } catch (IllegalArgumentException ignored) {
                // key khong phai UUID hop le, bo qua
            }
        }
    }

    public void save() {
        if (data == null) {
            data = new YamlConfiguration();
        }
        for (Map.Entry<UUID, String> entry : playerLang.entrySet()) {
            data.set(entry.getKey() + ".lang", entry.getValue());
        }
        for (Map.Entry<UUID, Boolean> entry : autoTranslateEnabled.entrySet()) {
            data.set(entry.getKey() + ".auto", entry.getValue());
        }
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Khong the luu playerdata.yml: " + e.getMessage());
        }
    }

    public String getLanguage(UUID uuid, String defaultLang) {
        return playerLang.getOrDefault(uuid, defaultLang);
    }

    public void setLanguage(UUID uuid, String lang) {
        playerLang.put(uuid, lang);
        save();
    }

    public boolean isAutoTranslateEnabled(UUID uuid, boolean defaultValue) {
        return autoTranslateEnabled.getOrDefault(uuid, defaultValue);
    }

    public void setAutoTranslate(UUID uuid, boolean enabled) {
        autoTranslateEnabled.put(uuid, enabled);
        save();
    }
}
