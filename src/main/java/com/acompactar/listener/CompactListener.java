package com.acompactar.listener;

import com.acompactar.ACompactar;
import com.acompactar.manager.CompactManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;

public class CompactListener implements Listener {

    private final ACompactar plugin;
    private final CompactManager compactManager;

    public CompactListener(ACompactar plugin, CompactManager compactManager) {
        this.plugin = plugin;
        this.compactManager = compactManager;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (compactManager.isCompacted(event.getItemInHand())) {
            event.setCancelled(true);
            plugin.getConfigManager().msg(event.getPlayer(), "messages.cannot-use-compacted");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        if (compactManager.isCompacted(event.getItem())) {
            event.setCancelled(true);
            plugin.getConfigManager().msg(event.getPlayer(), "messages.cannot-use-compacted");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item != null && compactManager.isCompacted(item) && event.getAction().isRightClick()) {
            event.setCancelled(true);
        }
    }
}
