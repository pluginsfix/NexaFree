package nexa.solution.manager;

import nexa.solution.config.Messages;
import nexa.solution.database.DatabaseManager;
import nexa.solution.hook.PlaceholderHook;
import nexa.solution.hook.VaultHook;
import nexa.solution.model.Reward;
import nexa.solution.model.RewardState;
import nexa.solution.model.RewardType;
import nexa.solution.model.StateVisual;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RewardManager {

    private final DatabaseManager database;
    private final VaultHook vaultHook;
    private final PlaceholderHook placeholderHook;
    private final Messages messages;
    private final Map<String, Reward> rewardsById = new LinkedHashMap<>();
    private final Map<Integer, Reward> rewardsBySlot = new LinkedHashMap<>();

    public RewardManager(DatabaseManager database, VaultHook vaultHook, PlaceholderHook placeholderHook, Messages messages) {
        this.database = database;
        this.vaultHook = vaultHook;
        this.placeholderHook = placeholderHook;
        this.messages = messages;
    }

    public void reload(FileConfiguration config) {
        rewardsById.clear();
        rewardsBySlot.clear();
        ConfigurationSection section = config.getConfigurationSection("rewards");
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection rewardSec = section.getConfigurationSection(id);
            if (rewardSec == null) {
                continue;
            }
            int slot = rewardSec.getInt("slot", -1);
            RewardType type = RewardType.valueOf(rewardSec.getString("type", "PLAYTIME").toUpperCase());
            long requiredMinutes = rewardSec.getLong("required-minutes", 0L);
            String condPerm = rewardSec.getString("condition.permission", "");
            String condPlaceholder = rewardSec.getString("condition.placeholder", "");
            String condEquals = rewardSec.getString("condition.equals", "");
            double vaultMoney = rewardSec.getDouble("vault-money", 0.0D);
            List<String> commands = rewardSec.getStringList("commands");

            Map<RewardState, StateVisual> states = new EnumMap<>(RewardState.class);
            ConfigurationSection statesSec = rewardSec.getConfigurationSection("states");
            if (statesSec != null) {
                for (RewardState state : RewardState.values()) {
                    ConfigurationSection stateSec = statesSec.getConfigurationSection(state.name().toLowerCase());
                    if (stateSec != null) {
                        Material mat = Material.matchMaterial(stateSec.getString("material", "STONE"));
                        if (mat == null) {
                            mat = Material.STONE;
                        }
                        int amount = Math.max(1, Math.min(64, stateSec.getInt("amount", 1)));
                        boolean glow = stateSec.getBoolean("glow", false);
                        String name = stateSec.getString("name", id);
                        List<String> lore = stateSec.getStringList("lore");
                        states.put(state, new StateVisual(mat, amount, glow, name, lore));
                    }
                }
            }

            Reward reward = new Reward(
                    id, slot, type, requiredMinutes,
                    condPerm, condPlaceholder, condEquals,
                    vaultMoney, commands, states
            );
            rewardsById.put(id, reward);
            if (slot >= 0) {
                rewardsBySlot.put(slot, reward);
            }
        }
    }

    public Collection<Reward> getRewards() {
        return Collections.unmodifiableCollection(rewardsById.values());
    }

    public Reward getReward(String id) {
        return rewardsById.get(id);
    }

    public Reward getRewardBySlot(int slot) {
        return rewardsBySlot.get(slot);
    }

    public int getTotalRewards() {
        return rewardsById.size();
    }

    public long getPlaytimeMinutes(Player player) {
        return player.getStatistic(Statistic.PLAY_ONE_MINUTE) / 1200L;
    }

    public String formatPlaytime(long totalMinutes) {
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        if (hours > 0) {
            return messages.getRaw("time-format")
                    .replace("%hours%", String.valueOf(hours))
                    .replace("%minutes%", String.valueOf(minutes));
        }
        return messages.getRaw("time-format-minutes-only")
                .replace("%minutes%", String.valueOf(minutes));
    }

    public RewardState getState(Player player, Reward reward) {
        if (database.isClaimed(player.getUniqueId(), reward.id())) {
            return RewardState.CLAIMED;
        }
        if (reward.type() == RewardType.PLAYTIME) {
            long played = getPlaytimeMinutes(player);
            return played >= reward.requiredMinutes() ? RewardState.AVAILABLE : RewardState.LOCKED;
        }
        boolean permOk = reward.conditionPermission().isEmpty() || player.hasPermission(reward.conditionPermission());
        boolean placeholderOk = true;
        if (!reward.conditionPlaceholder().isEmpty()) {
            String resolved = placeholderHook.setPlaceholders(player, reward.conditionPlaceholder());
            placeholderOk = resolved != null && resolved.equalsIgnoreCase(reward.conditionEquals());
        }
        return (permOk && placeholderOk) ? RewardState.AVAILABLE : RewardState.LOCKED;
    }

    public boolean claim(Player player, Reward reward) {
        RewardState state = getState(player, reward);
        if (state == RewardState.CLAIMED) {
            messages.send(player, "reward-already-claimed");
            return false;
        }
        if (state == RewardState.LOCKED) {
            if (reward.type() == RewardType.PLAYTIME) {
                long remaining = Math.max(0L, reward.requiredMinutes() - getPlaytimeMinutes(player));
                messages.send(player, "reward-locked-playtime", Map.of("%remaining_minutes%", String.valueOf(remaining)));
            } else {
                messages.send(player, "reward-locked-condition");
            }
            return false;
        }
        if (reward.vaultMoney() > 0 && !vaultHook.isAvailable()) {
            messages.send(player, "economy-unavailable");
            return false;
        }
        if (reward.vaultMoney() > 0 && !vaultHook.deposit(player, reward.vaultMoney())) {
            messages.send(player, "economy-unavailable");
            return false;
        }

        database.markClaimed(player.getUniqueId(), reward.id());

        for (String cmd : reward.commands()) {
            String parsed = cmd.replace("%player%", player.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
        }

        StateVisual visual = reward.states().get(RewardState.AVAILABLE);
        String rewardName = visual != null ? visual.name() : reward.id();
        messages.send(player, "reward-claimed", Map.of("%reward%", rewardName));
        return true;
    }
}
