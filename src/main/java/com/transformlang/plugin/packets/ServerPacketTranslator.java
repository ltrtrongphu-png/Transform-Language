package com.transformlang.plugin.packets;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import com.transformlang.plugin.TransformLanguage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Dung ProtocolLib de chan cac goi tin (packet) VAN BAN gui toi client va
 * thay the bang ban dich, cho tung nguoi choi da bat /transform.
 *
 * Cac loai duoc dich: chat he thong/action bar, title & subtitle, boss bar,
 * ten hien thi scoreboard (objective + team), header/footer tab list,
 * va tieu de cua so GUI (ruong, lo nung, de...).
 *
 * KHONG dich: ten/mo ta vat pham trong GUI (item display name/lore) - de
 * tranh chi phi hieu nang qua lon khi phai xu ly moi slot moi lan cap nhat.
 * Co the mo rong sau neu can.
 *
 * LUU Y VE PHIEN BAN: chi so field trong PacketContainer (vd: index 0, 1, 2)
 * duoc lay theo tai lieu cong khai cua ProtocolLib cho dong packet 1.19+.
 * Neu ban dung ban ProtocolLib qua cu/qua moi so voi Paper 1.21.4, hay kiem
 * tra lai bang lenh /protocollib packet <ten_packet> hoac doc changelog neu
 * mot truong nao do khong duoc dich dung.
 */
public class ServerPacketTranslator {

    private final TransformLanguage plugin;
    private final ProtocolManager protocolManager;
    private final TranslationCache cache = new TranslationCache();
    private final ComponentTranslator translator;

    public ServerPacketTranslator(TransformLanguage plugin) {
        this.plugin = plugin;
        this.protocolManager = ProtocolLibrary.getProtocolManager();
        this.translator = new ComponentTranslator(plugin, cache);
    }

    public void register() {
        FileConfiguration cfg = plugin.getConfig();
        if (!cfg.getBoolean("packet-translate.enabled", true)) {
            plugin.getLogger().info("Dich packet (GUI/scoreboard/...) dang bi tat trong config.yml");
            return;
        }

        if (cfg.getBoolean("packet-translate.chat-and-actionbar", true)) registerChatAndActionBar();
        if (cfg.getBoolean("packet-translate.titles", true)) registerTitles();
        if (cfg.getBoolean("packet-translate.bossbar", true)) registerBossBar();
        if (cfg.getBoolean("packet-translate.scoreboard", true)) registerScoreboard();
        if (cfg.getBoolean("packet-translate.tablist", true)) registerTabList();
        if (cfg.getBoolean("packet-translate.gui-title", true)) registerWindowTitle();
        if (cfg.getBoolean("packet-translate.gui-items", true)) registerGuiItems();

        plugin.getLogger().info("Da dang ky bo dich packet (ProtocolLib).");
    }

    public void clearCache() {
        cache.clear();
    }

    // ---- Dieu kien chung ----

    private boolean isEnabledFor(Player player) {
        UUID uuid = player.getUniqueId();
        return plugin.getPlayerLangManager().isAutoTranslateEnabled(uuid, false);
    }

    private String targetLangFor(Player player) {
        return plugin.getPlayerLangManager().getLanguage(player.getUniqueId(), "en");
    }

    /**
     * Doc component tai vi tri "index" trong danh sach ChatComponent cua packet,
     * dich noi dung plain-text (giu nguyen mau sac/style goc), va ghi de lai
     * NEU ban dich da co san trong cache. Neu chua co, packet giu nguyen ban goc
     * o lan gui nay va se duoc dich tu dong o cac lan gui/cap nhat sau.
     */
    private void translateChatComponentField(PacketContainer packet, int index, Player receiver) {
        try {
            WrappedChatComponent original = packet.getChatComponents().readSafely(index);
            if (original == null) return;

            String json = original.getJson();
            Component component = GsonComponentSerializer.gson().deserialize(json);
            String plain = PlainTextComponentSerializer.plainText().serialize(component);
            if (plain.isBlank()) return;

            String lang = targetLangFor(receiver);
            String translated = translator.getCachedOrQueue(plain, lang);
            if (translated == null || translated.equalsIgnoreCase(plain)) return;

            Component newComponent = Component.text(translated).style(component.style());
            String newJson = GsonComponentSerializer.gson().serialize(newComponent);
            packet.getChatComponents().writeSafely(index, WrappedChatComponent.fromJson(newJson));
        } catch (Exception e) {
            plugin.getLogger().fine("Bo qua 1 packet khong the dich (" + packet.getType() + "): " + e.getMessage());
        }
    }

    // ---- Chat he thong + action bar (SYSTEM_CHAT bao gom ca action bar tu 1.19+) ----

    private void registerChatAndActionBar() {
        protocolManager.addPacketListener(new PacketAdapter(plugin, ListenerPriority.NORMAL,
                PacketType.Play.Server.SYSTEM_CHAT) {
            @Override
            public void onPacketSending(PacketEvent event) {
                Player receiver = event.getPlayer();
                if (!isEnabledFor(receiver)) return;
                translateChatComponentField(event.getPacket(), 0, receiver);
            }
        });
    }

    // ---- Title / Subtitle ----

    private void registerTitles() {
        protocolManager.addPacketListener(new PacketAdapter(plugin, ListenerPriority.NORMAL,
                PacketType.Play.Server.SET_TITLE_TEXT, PacketType.Play.Server.SET_TITLE_SUBTITLE) {
            @Override
            public void onPacketSending(PacketEvent event) {
                Player receiver = event.getPlayer();
                if (!isEnabledFor(receiver)) return;
                translateChatComponentField(event.getPacket(), 0, receiver);
            }
        });
    }

    // ---- Boss bar (ten thanh mau) ----

    private void registerBossBar() {
        protocolManager.addPacketListener(new PacketAdapter(plugin, ListenerPriority.NORMAL,
                PacketType.Play.Server.BOSS) {
            @Override
            public void onPacketSending(PacketEvent event) {
                Player receiver = event.getPlayer();
                if (!isEnabledFor(receiver)) return;
                // Chi cac hanh dong ADD/UPDATE_NAME moi mang truong ten;
                // readSafely() se tra ve null va bi bo qua o cac hanh dong khac.
                translateChatComponentField(event.getPacket(), 0, receiver);
            }
        });
    }

    // ---- Scoreboard: ten hien thi objective + prefix/suffix/displayname cua team ----

    private void registerScoreboard() {
        protocolManager.addPacketListener(new PacketAdapter(plugin, ListenerPriority.NORMAL,
                PacketType.Play.Server.SCOREBOARD_OBJECTIVE) {
            @Override
            public void onPacketSending(PacketEvent event) {
                Player receiver = event.getPlayer();
                if (!isEnabledFor(receiver)) return;
                translateChatComponentField(event.getPacket(), 0, receiver);
            }
        });

        protocolManager.addPacketListener(new PacketAdapter(plugin, ListenerPriority.NORMAL,
                PacketType.Play.Server.SCOREBOARD_TEAM) {
            @Override
            public void onPacketSending(PacketEvent event) {
                Player receiver = event.getPlayer();
                if (!isEnabledFor(receiver)) return;
                // Vi tri field co the thay doi tuy phien ban ProtocolLib:
                // thuong la 0 = displayName, 1 = prefix, 2 = suffix.
                translateChatComponentField(event.getPacket(), 0, receiver);
                translateChatComponentField(event.getPacket(), 1, receiver);
                translateChatComponentField(event.getPacket(), 2, receiver);
            }
        });
    }

    // ---- Tab list header/footer ----

    private void registerTabList() {
        protocolManager.addPacketListener(new PacketAdapter(plugin, ListenerPriority.NORMAL,
                PacketType.Play.Server.PLAYER_LIST_HEADER_FOOTER) {
            @Override
            public void onPacketSending(PacketEvent event) {
                Player receiver = event.getPlayer();
                if (!isEnabledFor(receiver)) return;
                translateChatComponentField(event.getPacket(), 0, receiver); // header
                translateChatComponentField(event.getPacket(), 1, receiver); // footer
            }
        });
    }

    // ---- Tieu de cua so GUI (ruong, lo nung, de, thuong nhan...) ----

    private void registerWindowTitle() {
        protocolManager.addPacketListener(new PacketAdapter(plugin, ListenerPriority.NORMAL,
                PacketType.Play.Server.OPEN_WINDOW) {
            @Override
            public void onPacketSending(PacketEvent event) {
                Player receiver = event.getPlayer();
                if (!isEnabledFor(receiver)) return;
                translateChatComponentField(event.getPacket(), 0, receiver);
            }
        });
    }

    // ---- Ten + mo ta (lore) vat pham trong GUI ----
    //
    // Chi xu ly item CO ten/lore TUY CHINH (hasDisplayName()/hasLore()) -
    // day la phan lon "chi phi thap" vi da so item trong 1 GUI (vd: item
    // trang tri, khung vien...) khong co text rieng nen bi bo qua ngay lap tuc,
    // khong ton bat ky request dich nao.

    private void registerGuiItems() {
        int maxItemsPerPacket = Math.max(1, plugin.getConfig().getInt("packet-translate.max-items-per-packet", 90));

        protocolManager.addPacketListener(new PacketAdapter(plugin, ListenerPriority.NORMAL,
                PacketType.Play.Server.SET_SLOT) {
            @Override
            public void onPacketSending(PacketEvent event) {
                Player receiver = event.getPlayer();
                if (!isEnabledFor(receiver)) return;
                try {
                    PacketContainer packet = event.getPacket();
                    ItemStack item = packet.getItemModifier().readSafely(0);
                    ItemStack translated = translateItem(item, receiver);
                    if (translated != null) {
                        packet.getItemModifier().writeSafely(0, translated);
                    }
                } catch (Exception e) {
                    plugin.getLogger().fine("Bo qua SET_SLOT khong the dich: " + e.getMessage());
                }
            }
        });

        protocolManager.addPacketListener(new PacketAdapter(plugin, ListenerPriority.NORMAL,
                PacketType.Play.Server.WINDOW_ITEMS) {
            @Override
            public void onPacketSending(PacketEvent event) {
                Player receiver = event.getPlayer();
                if (!isEnabledFor(receiver)) return;
                try {
                    PacketContainer packet = event.getPacket();
                    List<ItemStack> items = packet.getItemListModifier().readSafely(0);
                    if (items == null || items.isEmpty()) return;

                    // Gioi han so item xu ly moi packet de tranh lag khi mo
                    // rem/tui do rat lon - cac item vuot gioi han giu nguyen ban goc.
                    List<ItemStack> newList = new ArrayList<>(items.size());
                    int processed = 0;
                    for (ItemStack item : items) {
                        if (processed < maxItemsPerPacket) {
                            ItemStack translated = translateItem(item, receiver);
                            newList.add(translated != null ? translated : item);
                            processed++;
                        } else {
                            newList.add(item);
                        }
                    }
                    packet.getItemListModifier().writeSafely(0, newList);
                } catch (Exception e) {
                    plugin.getLogger().fine("Bo qua WINDOW_ITEMS khong the dich: " + e.getMessage());
                }
            }
        });
    }

    /**
     * Dich ten + lore cua 1 item neu can. Tra ve null neu item khong can
     * thay doi (khong co ten/lore, hoac chua co ban dich trong cache) -
     * truong hop null nghia la GIU NGUYEN item goc, khong ghi de packet.
     */
    private ItemStack translateItem(ItemStack item, Player receiver) {
        if (item == null || item.getType().isAir()) return null;

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        // Bo qua ngay tu dau neu item khong co text tuy chinh - day la
        // phan lon cac item trong game, giup tranh chi phi khong can thiet.
        if (!meta.hasDisplayName() && !meta.hasLore()) return null;

        String lang = targetLangFor(receiver);
        boolean changed = false;

        ItemStack clone = item.clone();
        ItemMeta newMeta = clone.getItemMeta();
        if (newMeta == null) return null;

        if (meta.hasDisplayName()) {
            Component name = meta.displayName();
            if (name != null) {
                String plain = PlainTextComponentSerializer.plainText().serialize(name);
                String translated = translator.getCachedOrQueue(plain, lang);
                if (translated != null && !translated.equalsIgnoreCase(plain)) {
                    newMeta.displayName(Component.text(translated).style(name.style()));
                    changed = true;
                }
            }
        }

        if (meta.hasLore()) {
            List<Component> lore = meta.lore();
            if (lore != null && !lore.isEmpty()) {
                List<Component> newLore = new ArrayList<>(lore.size());
                boolean loreChanged = false;
                for (Component line : lore) {
                    String plain = PlainTextComponentSerializer.plainText().serialize(line);
                    if (plain.isBlank()) {
                        newLore.add(line);
                        continue;
                    }
                    String translated = translator.getCachedOrQueue(plain, lang);
                    if (translated != null && !translated.equalsIgnoreCase(plain)) {
                        newLore.add(Component.text(translated).style(line.style()));
                        loreChanged = true;
                    } else {
                        newLore.add(line);
                    }
                }
                if (loreChanged) {
                    newMeta.lore(newLore);
                    changed = true;
                }
            }
        }

        if (!changed) return null;
        clone.setItemMeta(newMeta);
        return clone;
    }
}
