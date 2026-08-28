package com.transformlang.plugin.packets;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cache trong bo nho: text goc -> (ma ngon ngu -> ban dich).
 * Giup tranh goi API dich lai cho cung mot doan text (vd: ten GUI,
 * tieu de scoreboard, tin nhan lap lai...) moi khi packet duoc gui.
 */
public class TranslationCache {

    private final Map<String, Map<String, String>> store = new ConcurrentHashMap<>();

    public String get(String text, String lang) {
        Map<String, String> perLang = store.get(text);
        return perLang == null ? null : perLang.get(lang);
    }

    public void put(String text, String lang, String translated) {
        store.computeIfAbsent(text, t -> new ConcurrentHashMap<>()).put(lang, translated);
    }

    public void clear() {
        store.clear();
    }
}
