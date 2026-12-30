package com.acompactar.manager;

import com.acompactar.ACompactar;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class CompactManager {

    private static final int ONE_INVENTORY_UNITS = 36 * 64; // 2304

    private final ACompactar plugin;
    private final NamespacedKey amountKey;
    private final NamespacedKey materialKey;
    private final NamespacedKey cropItemKey;
    private final NamespacedKey afarmCropKey;

    private final Set<Material> allowedMaterials = EnumSet.noneOf(Material.class);
    private final Map<String, String> displayNames = new HashMap<>();
    // shortcut: auto-compactar fica em memória e reseta ao reiniciar o servidor
    private final Set<UUID> autoCompact = new HashSet<>();

    private int maxPerItem = ONE_INVENTORY_UNITS;
    private int minToCompact = 2;
    private BukkitTask autoTask;

    public CompactManager(ACompactar plugin) {
        this.plugin = plugin;
        this.amountKey = new NamespacedKey(plugin, "amount");
        this.materialKey = new NamespacedKey(plugin, "source_material");
        this.cropItemKey = new NamespacedKey(plugin, "crop_item");
        this.afarmCropKey = new NamespacedKey("afarm", "crop_item");
        reload();
    }

    public void reload() {
        stop();
        allowedMaterials.clear();
        displayNames.clear();

        var config = plugin.getConfig();
        maxPerItem = Math.max(64, config.getInt("options.max-per-item", ONE_INVENTORY_UNITS));
        minToCompact = Math.max(2, config.getInt("options.min-to-compact", 2));

        for (String name : config.getStringList("compactable-materials")) {
            Material mat = Material.matchMaterial(name);
            if (mat != null && mat.isItem()) {
                allowedMaterials.add(mat);
            }
        }

        var namesSection = config.getConfigurationSection("display-names");
        if (namesSection != null) {
            for (String key : namesSection.getKeys(false)) {
                displayNames.put(key.toLowerCase(Locale.ROOT), namesSection.getString(key));
            }
        }

        long interval = Math.max(20L, config.getLong("options.auto-interval-ticks", 40L));
        autoTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (UUID uuid : List.copyOf(autoCompact)) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null && player.hasPermission("acompactar.usar")) {
                    compactInventory(player, true);
                }
            }
        }, interval, interval);
    }

    public void stop() {
        if (autoTask != null) {
            autoTask.cancel();
            autoTask = null;
        }
    }

    public boolean toggleAuto(UUID uuid) {
        if (autoCompact.remove(uuid)) return false;
        autoCompact.add(uuid);
        return true;
    }

    public boolean isAutoEnabled(UUID uuid) {
        return autoCompact.contains(uuid);
    }

    public boolean isCompacted(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(amountKey, PersistentDataType.INTEGER);
    }

    public int compactInventory(Player player, boolean silent) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getStorageContents();

        // Agrupa slots elegíveis por (material + afarm:crop_item)
        Map<CompactKey, List<Integer>> slotsByKey = new LinkedHashMap<>();
        Map<CompactKey, Long> totalByKey = new LinkedHashMap<>();
        Map<CompactKey, Integer> compactedItemCountByKey = new HashMap<>();

        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || item.getType().isAir()) continue;

            if (isCompacted(item)) {
                PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
                int stored = pdc.getOrDefault(amountKey, PersistentDataType.INTEGER, 0);
                if (stored <= 0) continue;
                String matName = pdc.get(materialKey, PersistentDataType.STRING);
                Material mat = matName != null ? Material.matchMaterial(matName) : item.getType();
                if (mat == null) mat = item.getType();
                String cropId = pdc.get(cropItemKey, PersistentDataType.STRING);

                CompactKey key = new CompactKey(mat, cropId);
                slotsByKey.computeIfAbsent(key, k -> new ArrayList<>()).add(slot);
                totalByKey.merge(key, (long) stored * item.getAmount(), Long::sum);
                compactedItemCountByKey.merge(key, item.getAmount(), Integer::sum);
                continue;
            }

            CompactKey key = extractCompactableKey(item);
            if (key == null) continue;

            slotsByKey.computeIfAbsent(key, k -> new ArrayList<>()).add(slot);
            totalByKey.merge(key, (long) item.getAmount(), Long::sum);
        }

        int totalCompactedUnits = 0;
        int totalCreatedItems = 0;

        for (Map.Entry<CompactKey, List<Integer>> entry : slotsByKey.entrySet()) {
            CompactKey key = entry.getKey();
            long totalUnits = totalByKey.getOrDefault(key, 0L);
            if (totalUnits < minToCompact) continue;

            List<Integer> slots = entry.getValue();
            int existingCompacted = compactedItemCountByKey.getOrDefault(key, 0);
            int neededItems = (int) ((totalUnits + maxPerItem - 1) / maxPerItem);

            // Evita reescrever se já estiver no número mínimo possível de itens compactados
            if (existingCompacted == slots.size() && neededItems == existingCompacted && slots.size() == 1) {
                continue;
            }

            for (int slot : slots) {
                inv.setItem(slot, null);
            }

            long remaining = totalUnits;
            while (remaining > 0) {
                int chunk = (int) Math.min(maxPerItem, remaining);
                ItemStack compacted = createCompactedItem(key, chunk);
                Map<Integer, ItemStack> overflow = inv.addItem(compacted);
                for (ItemStack drop : overflow.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), drop);
                }
                remaining -= chunk;
                totalCreatedItems++;
            }
            totalCompactedUnits += (int) totalUnits;
        }

        if (!silent) {
            ConfigManager cfg = plugin.getConfigManager();
            if (totalCompactedUnits == 0) {
                cfg.msg(player, "messages.nothing-to-compact");
            } else {
                cfg.msg(player, "messages.compacted",
                        "units", String.valueOf(totalCompactedUnits),
                        "items", String.valueOf(totalCreatedItems));
            }
        }
        return totalCompactedUnits;
    }

    public void uncompactHand(Player player) {
        ConfigManager cfg = plugin.getConfigManager();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!isCompacted(hand)) {
            cfg.msg(player, "messages.hold-compacted");
            return;
        }

        PersistentDataContainer pdc = hand.getItemMeta().getPersistentDataContainer();
        int storedPerItem = pdc.getOrDefault(amountKey, PersistentDataType.INTEGER, 0);
        if (storedPerItem <= 0) return;

        String matName = pdc.get(materialKey, PersistentDataType.STRING);
        Material mat = matName != null ? Material.matchMaterial(matName) : hand.getType();
        if (mat == null) mat = hand.getType();
        String cropId = pdc.get(cropItemKey, PersistentDataType.STRING);

        int maxStack = mat.getMaxStackSize();
        int freeCapacity = countFreeCapacity(player.getInventory(), mat, maxStack);
        if (freeCapacity <= 0) {
            cfg.msg(player, "messages.inventory-full");
            return;
        }

        int toExtract = Math.min(storedPerItem, freeCapacity);
        int leftover = storedPerItem - toExtract;

        // Remove 1 unidade do item compactado da mão
        if (hand.getAmount() > 1) {
            hand.setAmount(hand.getAmount() - 1);
            player.getInventory().setItemInMainHand(hand);
            if (leftover > 0) {
                player.getInventory().addItem(createCompactedItem(new CompactKey(mat, cropId), leftover));
            }
        } else {
            player.getInventory().setItemInMainHand(leftover > 0
                    ? createCompactedItem(new CompactKey(mat, cropId), leftover)
                    : null);
        }

        int rem = toExtract;
        while (rem > 0) {
            int give = Math.min(maxStack, rem);
            ItemStack restored = createRestoredItem(mat, cropId, give);
            player.getInventory().addItem(restored);
            rem -= give;
        }

        cfg.msg(player, "messages.uncompacted", "units", String.valueOf(toExtract));
    }

    private CompactKey extractCompactableKey(ItemStack item) {
        if (item.hasItemMeta()) {
            PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
            String cropId = pdc.get(afarmCropKey, PersistentDataType.STRING);
            if (cropId != null) {
                return new CompactKey(item.getType(), cropId);
            }
            // Não compacta itens customizados desconhecidos (ferramentas, sementes, livros, etc.)
            if (item.getItemMeta().hasDisplayName() || item.getItemMeta().hasEnchants() || !pdc.getKeys().isEmpty()) {
                return null;
            }
        }
        return allowedMaterials.contains(item.getType()) ? new CompactKey(item.getType(), null) : null;
    }

    private ItemStack createCompactedItem(CompactKey key, int units) {
        ItemStack item = new ItemStack(key.material(), 1);
        ItemMeta meta = item.getItemMeta();
        ConfigManager cfg = plugin.getConfigManager();

        String label = resolveLabel(key);
        meta.displayName(cfg.toComponent(
                "<gradient:#00C9FF:#92FE9D>" + label + " Compactado</gradient> &7[" + units + "x]"
        ));
        meta.lore(List.of(
                cfg.toComponent(""),
                cfg.toComponent("<gradient:#00C9FF:#92FE9D>◆ Quantidade:</gradient> &f" + units + " &7/ " + maxPerItem),
                cfg.toComponent(""),
                cfg.toComponent("&7Use /vender para vender tudo de uma vez"),
                cfg.toComponent("&7ou /descompactar segurando este item.")
        ));
        meta.addEnchant(Enchantment.SHARPNESS, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(amountKey, PersistentDataType.INTEGER, units);
        pdc.set(materialKey, PersistentDataType.STRING, key.material().name());
        if (key.cropId() != null) {
            pdc.set(cropItemKey, PersistentDataType.STRING, key.cropId());
        }

        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createRestoredItem(Material mat, String cropId, int amount) {
        ItemStack item = new ItemStack(mat, amount);
        if (cropId != null) {
            ItemMeta meta = item.getItemMeta();
            ConfigManager cfg = plugin.getConfigManager();
            String label = displayNames.getOrDefault(cropId.toLowerCase(Locale.ROOT), cropId);
            meta.displayName(cfg.toComponent("<gradient:#56AB2F:#A8E063>" + label + " Especial</gradient>"));
            meta.lore(List.of(
                    cfg.toComponent(""),
                    cfg.toComponent("&7Item especial de farm."),
                    cfg.toComponent("&7Use para compactar e vender.")
            ));
            meta.getPersistentDataContainer().set(afarmCropKey, PersistentDataType.STRING, cropId);
            item.setItemMeta(meta);
        }
        return item;
    }

    private String resolveLabel(CompactKey key) {
        if (key.cropId() != null) {
            String named = displayNames.get(key.cropId().toLowerCase(Locale.ROOT));
            if (named != null) return named;
        }
        String matNamed = displayNames.get(key.material().name().toLowerCase(Locale.ROOT));
        if (matNamed != null) return matNamed;
        return key.material().name().replace('_', ' ');
    }

    private int countFreeCapacity(PlayerInventory inv, Material mat, int maxStack) {
        int capacity = 0;
        for (ItemStack slot : inv.getStorageContents()) {
            if (slot == null || slot.getType().isAir()) {
                capacity += maxStack;
            }
        }
        return capacity;
    }

    private record CompactKey(Material material, String cropId) {}
}
