package com.acompactar;

import com.acompactar.commands.CompactCommands;
import com.acompactar.listener.CompactListener;
import com.acompactar.manager.CompactManager;
import com.acompactar.manager.ConfigManager;
import com.acompactar.menu.CompactMenu;
import org.bukkit.plugin.java.JavaPlugin;

public final class ACompactar extends JavaPlugin {

    private static ACompactar instance;

    private ConfigManager configManager;
    private CompactManager compactManager;

    @Override
    public void onLoad() {
        instance = this;
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        configManager = new ConfigManager(this);
        compactManager = new CompactManager(this);
        CompactMenu compactMenu = new CompactMenu(this, compactManager);

        getServer().getPluginManager().registerEvents(new CompactListener(this, compactManager), this);
        getServer().getPluginManager().registerEvents(compactMenu, this);
        new CompactCommands(this, compactManager, compactMenu);

        getLogger().info("aCompactar habilitado com sucesso!");
    }

    @Override
    public void onDisable() {
        if (compactManager != null) compactManager.stop();
        getLogger().info("aCompactar desabilitado.");
    }

    public static ACompactar getInstance() { return instance; }
    public ConfigManager getConfigManager() { return configManager; }
    public CompactManager getCompactManager() { return compactManager; }
}
