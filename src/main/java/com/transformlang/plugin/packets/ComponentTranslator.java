package com.transformlang.plugin.packets;

import com.transformlang.plugin.TransformLanguage;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lop trung gian: doc ban dich tu cache (khong bao gio block luong hien tai).
 * Neu chua co trong cache, kich hoat dich bat dong bo o nen va luu vao cache
 * de LAN GUI PACKET TIEP THEO (vd: scoreboard cap nhat lai, GUI mo lai...)
 * se hien thi ban dich.
 *
 * CHONG TRUNG LAP: neu nhieu packet/slot cung yeu cau dich MOT DOAN TEXT
 * GIONG HET NHAU cung luc (vi du: 20 item cung ten trong 1 GUI shop), chi
 * mot yeu cau duy nhat duoc gui di - cac yeu cau con lai bi bo qua cho toi
 * khi yeu cau dau tien hoan tat. Day la co che quan trong nhat giup GUI
 * nhieu item khong lam nghen he thong dich.
 */
public class ComponentTranslator {

    private final TransformLanguage plugin;
    private final TranslationCache cache;
    private final Set<String> pending = ConcurrentHashMap.newKeySet();

    public ComponentTranslator(TransformLanguage plugin, TranslationCache cache) {
        this.plugin = plugin;
        this.cache = cache;
    }

    /**
     * Tra ve ban dich neu da co san trong cache, khong thi tra ve null
     * (va am tham dich o nen de lan sau co san trong cache, tru khi da
     * co 1 yeu cau giong het dang cho xu ly).
     */
    public String getCachedOrQueue(String plainText, String targetLang) {
        if (plainText == null || plainText.isBlank()) {
            return null;
        }

        String cached = cache.get(plainText, targetLang);
        if (cached != null) {
            return cached;
        }

        String key = targetLang + "\u0000" + plainText;
        if (!pending.add(key)) {
            // Da co 1 yeu cau dich giong het dang trong hang doi, khong gui them.
            return null;
        }

        String sourceLang = plugin.getConfig().getString("default-source-language", "auto");
        plugin.getTranslationService().translateAsync(plainText, sourceLang, targetLang)
                .whenComplete((result, error) -> {
                    pending.remove(key);
                    if (result != null && !result.isBlank()) {
                        cache.put(plainText, targetLang, result);
                    }
                });
        return null;
    }
}
