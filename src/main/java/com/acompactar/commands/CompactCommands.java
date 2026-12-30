package com.acompactar.commands;

import com.acompactar.ACompactar;
import com.acompactar.manager.CompactManager;
import com.acompactar.manager.ConfigManager;
import com.acompactar.menu.CompactMenu;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class CompactCommands {

    private final ACompactar plugin;
    private final CompactManager compactManager;
    private final CompactMenu compactMenu;
    private final ConfigManager cfg;

    public CompactCommands(ACompactar plugin, CompactManager compactManager, CompactMenu compactMenu) {
        this.plugin = plugin;
        this.compactManager = compactManager;
        this.compactMenu = compactMenu;
        this.cfg = plugin.getConfigManager();

        register("compactar", new CompactCmd());
        register("descompactar", new UncompactCmd());
        register("acompactar", new AdminCmd());
    }

    private void register(String name, CommandExecutor executor) {
        PluginCommand cmd = plugin.getCommand(name);
        if (cmd == null) return;
        cmd.setExecutor(executor);
        if (executor instanceof TabCompleter completer) {
            cmd.setTabCompleter(completer);
        }
    }

    private class CompactCmd implements CommandExecutor, TabCompleter {
        @Override
        public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                cfg.msg(sender, "commands.player-only");
                return true;
            }
            if (!player.hasPermission("acompactar.usar")) {
                cfg.msg(player, "commands.no-permission");
                return true;
            }

            if (args.length == 1 && args[0].equalsIgnoreCase("auto")) {
                boolean enabled = compactManager.toggleAuto(player.getUniqueId());
                cfg.msg(player, enabled ? "messages.auto-on" : "messages.auto-off");
                return true;
            }

            if (args.length == 1 && args[0].equalsIgnoreCase("menu")) {
                compactMenu.open(player);
                return true;
            }

            compactManager.compactInventory(player, false);
            return true;
        }

        @Override
        public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
            if (args.length == 1) {
                String lower = args[0].toLowerCase();
                List<String> out = new ArrayList<>();
                for (String opt : List.of("menu", "auto")) {
                    if (opt.startsWith(lower)) out.add(opt);
                }
                return out;
            }
            return List.of();
        }
    }

    private class UncompactCmd implements CommandExecutor {
        @Override
        public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                cfg.msg(sender, "commands.player-only");
                return true;
            }
            if (!player.hasPermission("acompactar.usar")) {
                cfg.msg(player, "commands.no-permission");
                return true;
            }
            compactManager.uncompactHand(player);
            return true;
        }
    }

    private class AdminCmd implements CommandExecutor, TabCompleter {
        @Override
        public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
            if (!sender.hasPermission("acompactar.admin")) {
                cfg.msg(sender, "commands.no-permission");
                return true;
            }
            if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
                cfg.reload();
                compactManager.reload();
                cfg.msg(sender, "messages.reloaded");
                return true;
            }
            cfg.msg(sender, "messages.usage-admin");
            return true;
        }

        @Override
        public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
            if (args.length == 1 && "reload".startsWith(args[0].toLowerCase())) {
                return List.of("reload");
            }
            return List.of();
        }
    }
}
