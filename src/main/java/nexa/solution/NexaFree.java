package nexa.solution;

import nexa.solution.command.FreeCommand;
import nexa.solution.command.NexaFreeCommand;
import nexa.solution.config.Messages;
import nexa.solution.database.DatabaseManager;
import nexa.solution.hook.PlaceholderHook;
import nexa.solution.hook.VaultHook;
import nexa.solution.listener.InventoryListener;
import nexa.solution.listener.PlayerListener;
import nexa.solution.listener.ServiceListener;
import nexa.solution.manager.RewardManager;
import nexa.solution.menu.MenuManager;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.SQLException;

public final class NexaFree extends JavaPlugin {

    private Messages messages;
    private DatabaseManager database;
    private VaultHook vaultHook;
    private PlaceholderHook placeholderHook;
    private RewardManager rewardManager;
    private MenuManager menuManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.messages = new Messages(this);
        this.database = new DatabaseManager(new File(getDataFolder(), "data.db"));
        try {
            database.init();
        } catch (SQLException e) {
            getLogger().severe("Failed to initialize SQLite database: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.vaultHook = new VaultHook();
        this.vaultHook.refresh();
        this.placeholderHook = new PlaceholderHook();
        this.rewardManager = new RewardManager(database, vaultHook, placeholderHook, messages);
        this.rewardManager.reload(getConfig());
        this.menuManager = new MenuManager(rewardManager, database, placeholderHook, getConfig());

        for (Player player : Bukkit.getOnlinePlayers()) {
            database.loadPlayer(player.getUniqueId());
        }

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new InventoryListener(rewardManager, menuManager), this);
        pm.registerEvents(new PlayerListener(database), this);
        pm.registerEvents(new ServiceListener(vaultHook), this);

        PluginCommand freeCmd = getCommand("free");
        if (freeCmd != null) {
            freeCmd.setExecutor(new FreeCommand(menuManager, messages));
        }

        PluginCommand adminCmd = getCommand("nexafree");
        if (adminCmd != null) {
            NexaFreeCommand adminExecutor = new NexaFreeCommand(this, messages, database, rewardManager);
            adminCmd.setExecutor(adminExecutor);
            adminCmd.setTabCompleter(adminExecutor);
        }
    }

    @Override
    public void onDisable() {
        if (database != null) {
            database.close();
        }
    }

    public void reloadPlugin() {
        reloadConfig();
        messages.reload();
        rewardManager.reload(getConfig());
        menuManager.reload(getConfig());
    }
}
