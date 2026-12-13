package nexa.solution.command;

import nexa.solution.NexaFree;
import nexa.solution.config.Messages;
import nexa.solution.database.DatabaseManager;
import nexa.solution.manager.RewardManager;
import nexa.solution.model.Reward;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class NexaFreeCommand implements CommandExecutor, TabCompleter {

    private final NexaFree plugin;
    private final Messages messages;
    private final DatabaseManager database;
    private final RewardManager rewardManager;

    public NexaFreeCommand(NexaFree plugin, Messages messages, DatabaseManager database, RewardManager rewardManager) {
        this.plugin = plugin;
        this.messages = messages;
        this.database = database;
        this.rewardManager = rewardManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("nexafree.admin")) {
            messages.send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            messages.send(sender, "admin-usage");
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            plugin.reloadPlugin();
            messages.send(sender, "reload-success");
            return true;
        }
        if (args[0].equalsIgnoreCase("reset")) {
            if (args.length < 2) {
                messages.send(sender, "reset-usage");
                return true;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(args[1]);
            if (target == null) {
                Player online = Bukkit.getPlayerExact(args[1]);
                if (online == null) {
                    messages.send(sender, "player-not-found", Map.of("%player%", args[1]));
                    return true;
                }
                target = online;
            }
            if (args.length == 2) {
                database.resetAll(target.getUniqueId());
                messages.send(sender, "reset-all-success", Map.of("%player%", args[1]));
                return true;
            }
            String rewardId = args[2];
            if (rewardManager.getReward(rewardId) == null) {
                messages.send(sender, "reward-not-found", Map.of("%reward%", rewardId));
                return true;
            }
            database.resetOne(target.getUniqueId(), rewardId);
            messages.send(sender, "reset-one-success", Map.of("%player%", args[1], "%reward%", rewardId));
            return true;
        }
        messages.send(sender, "admin-usage");
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("nexafree.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            return filterPrefix(List.of("reload", "reset"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("reset")) {
            List<String> names = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                names.add(player.getName());
            }
            return filterPrefix(names, args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("reset")) {
            List<String> ids = new ArrayList<>();
            for (Reward reward : rewardManager.getRewards()) {
                ids.add(reward.id());
            }
            return filterPrefix(ids, args[2]);
        }
        return List.of();
    }

    private List<String> filterPrefix(List<String> options, String prefix) {
        String lower = prefix.toLowerCase();
        List<String> result = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase().startsWith(lower)) {
                result.add(option);
            }
        }
        return result;
    }
}
