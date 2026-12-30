package com.acompactar.menu;

import com.acompactar.ACompactar;
import com.acompactar.manager.CompactManager;
import com.acompactar.manager.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.UUID;

public class CompactMenu implements Listener {

    private static final int SLOT_AUTO = 11;
    private static final int SLOT_COMPACT_NOW = 13;
    private static final int SLOT_UNCOMPACT = 15;

    private final ACompactar plugin;
    private final CompactManager compactManager;

    public CompactMenu(ACompactar plugin, CompactManager compactManager) {
        this.plugin = plugin;
        this.compactManager = compactManager;
    }

    public void open(Player player) {
        ConfigManager cfg = plugin.getConfigManager();
        Inventory inv = Bukkit.createInventory(
                new CompactMenuHolder(),
                27,
                cfg.toComponent("<gradient:#00C9FF:#92FE9D>Menu de Compactação</gradient>")
        );
        updateItems(inv, player.getUniqueId());
        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof CompactMenuHolder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (event.getRawSlot() < 0 || event.getRawSlot() >= event.getInventory().getSize()) {
            return;
        }

        ConfigManager cfg = plugin.getConfigManager();
        int slot = event.getRawSlot();
        if (slot == SLOT_AUTO) {
            boolean enabled = compactManager.toggleAuto(player.getUniqueId());
            cfg.msg(player, enabled ? "messages.auto-on" : "messages.auto-off");
            updateItems(event.getInventory(), player.getUniqueId());
        } else if (slot == SLOT_COMPACT_NOW) {
            player.closeInventory();
            compactManager.compactInventory(player, false);
        } else if (slot == SLOT_UNCOMPACT) {
            player.closeInventory();
            compactManager.uncompactHand(player);
        }
    }

    private void updateItems(Inventory inv, UUID uuid) {
        ConfigManager cfg = plugin.getConfigManager();
        boolean autoEnabled = compactManager.isAutoEnabled(uuid);

        ItemStack autoItem = new ItemStack(autoEnabled ? Material.LIME_DYE : Material.GRAY_DYE);
        ItemMeta autoMeta = autoItem.getItemMeta();
        autoMeta.displayName(cfg.toComponent(autoEnabled
                ? "<gradient:#00C9FF:#92FE9D>Auto-Compactar</gradient>"
                : "<gradient:#FF416C:#FF4B2B>Auto-Compactar</gradient>"));
        autoMeta.lore(List.of(
                cfg.toComponent("&7Compacta seu inventário automaticamente."),
                cfg.toComponent(""),
                cfg.toComponent("&7Status: " + (autoEnabled ? "&aAtivado" : "&cDesativado")),
                cfg.toComponent("&eClique para alternar.")
        ));
        autoItem.setItemMeta(autoMeta);
        inv.setItem(SLOT_AUTO, autoItem);

        ItemStack nowItem = new ItemStack(Material.PISTON);
        ItemMeta nowMeta = nowItem.getItemMeta();
        nowMeta.displayName(cfg.toComponent("<gradient:#F7971E:#FFD200>Compactar Agora</gradient>"));
        nowMeta.lore(List.of(
                cfg.toComponent("&7Compacta todos os itens elegíveis"),
                cfg.toComponent("&7do seu inventário (até 1 inv por item)."),
                cfg.toComponent(""),
                cfg.toComponent("&eClique para compactar.")
        ));
        nowItem.setItemMeta(nowMeta);
        inv.setItem(SLOT_COMPACT_NOW, nowItem);

        ItemStack uncompactItem = new ItemStack(Material.HOPPER);
        ItemMeta uncompactMeta = uncompactItem.getItemMeta();
        uncompactMeta.displayName(cfg.toComponent("<gradient:#8E54E9:#4776E6>Descompactar Mão</gradient>"));
        uncompactMeta.lore(List.of(
                cfg.toComponent("&7Descompacta o item compactado"),
                cfg.toComponent("&7que estiver na sua mão principal."),
                cfg.toComponent(""),
                cfg.toComponent("&eClique para descompactar.")
        ));
        uncompactItem.setItemMeta(uncompactMeta);
        inv.setItem(SLOT_UNCOMPACT, uncompactItem);
    }

    private static final class CompactMenuHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }
}
