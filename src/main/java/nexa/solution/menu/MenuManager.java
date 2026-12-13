package nexa.solution.menu;

import net.kyori.adventure.text.Component;
import nexa.solution.config.Messages;
import nexa.solution.database.DatabaseManager;
import nexa.solution.hook.PlaceholderHook;
import nexa.solution.manager.RewardManager;
import nexa.solution.model.Reward;
import nexa.solution.model.RewardState;
import nexa.solution.model.StateVisual;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

public final class MenuManager {

    private final RewardManager rewardManager;
    private final DatabaseManager database;
    private final PlaceholderHook placeholderHook;
    private FileConfiguration config;
    private int closeSlot = -1;

    public MenuManager(RewardManager rewardManager, DatabaseManager database, PlaceholderHook placeholderHook, FileConfiguration config) {
        this.rewardManager = rewardManager;
        this.database = database;
        this.placeholderHook = placeholderHook;
        this.config = config;
        reload(config);
    }

    public void reload(FileConfiguration config) {
        this.config = config;
        if (config.getBoolean("menu.close-item.enabled", false)) {
            this.closeSlot = config.getInt("menu.close-item.slot", 49);
        } else {
            this.closeSlot = -1;
        }
    }

    public int getCloseSlot() {
        return closeSlot;
    }

    public void open(Player player) {
        String titleRaw = config.getString("menu.title", "Rewards");
        int size = config.getInt("menu.size", 54);
        if (size % 9 != 0 || size < 9 || size > 54) {
            size = 54;
        }

        MenuHolder holder = new MenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, size, Messages.colorize(titleRaw));
        holder.setInventory(inventory);

        long playtimeMinutes = rewardManager.getPlaytimeMinutes(player);
        String playtimeFormatted = rewardManager.formatPlaytime(playtimeMinutes);
        int claimedCount = database.getClaimedCount(player.getUniqueId());
        int totalCount = rewardManager.getTotalRewards();

        if (config.getBoolean("menu.filler.enabled", false)) {
            Material fillerMat = Material.matchMaterial(config.getString("menu.filler.material", "GRAY_STAINED_GLASS_PANE"));
            if (fillerMat != null) {
                ItemStack filler = createItem(fillerMat, 1, false, config.getString("menu.filler.name", " "), List.of(), player);
                for (int slot : config.getIntegerList("menu.filler.slots")) {
                    if (slot >= 0 && slot < size) {
                        inventory.setItem(slot, filler);
                    }
                }
            }
        }

        if (config.getBoolean("menu.info-item.enabled", false)) {
            int slot = config.getInt("menu.info-item.slot", 4);
            if (slot >= 0 && slot < size) {
                Material mat = Material.matchMaterial(config.getString("menu.info-item.material", "PLAYER_HEAD"));
                if (mat == null) {
                    mat = Material.PLAYER_HEAD;
                }
                String name = replaceInfoPlaceholders(config.getString("menu.info-item.name", ""), player, playtimeFormatted, claimedCount, totalCount);
                List<String> lore = new ArrayList<>();
                for (String line : config.getStringList("menu.info-item.lore")) {
                    lore.add(replaceInfoPlaceholders(line, player, playtimeFormatted, claimedCount, totalCount));
                }
                inventory.setItem(slot, createItem(mat, 1, false, name, lore, player));
            }
        }

        if (closeSlot >= 0 && closeSlot < size) {
            Material mat = Material.matchMaterial(config.getString("menu.close-item.material", "BARRIER"));
            if (mat == null) {
                mat = Material.BARRIER;
            }
            String name = config.getString("menu.close-item.name", "");
            List<String> lore = config.getStringList("menu.close-item.lore");
            inventory.setItem(closeSlot, createItem(mat, 1, false, name, lore, player));
        }

        for (Reward reward : rewardManager.getRewards()) {
            if (reward.slot() < 0 || reward.slot() >= size) {
                continue;
            }
            RewardState state = rewardManager.getState(player, reward);
            StateVisual visual = reward.states().get(state);
            if (visual == null) {
                continue;
            }
            long remaining = Math.max(0L, reward.requiredMinutes() - playtimeMinutes);
            String name = replaceRewardPlaceholders(visual.name(), player, reward, remaining);
            List<String> lore = new ArrayList<>();
            for (String line : visual.lore()) {
                lore.add(replaceRewardPlaceholders(line, player, reward, remaining));
            }
            inventory.setItem(reward.slot(), createItem(visual.material(), visual.amount(), visual.glow(), name, lore, player));
        }

        player.openInventory(inventory);
    }

    private ItemStack createItem(Material material, int amount, boolean glow, String name, List<String> loreRaw, Player player) {
        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        if (meta instanceof SkullMeta skullMeta) {
            skullMeta.setOwningPlayer(player);
        }
        meta.displayName(Messages.colorize(placeholderHook.setPlaceholders(player, name)));
        if (!loreRaw.isEmpty()) {
            List<Component> lore = new ArrayList<>(loreRaw.size());
            for (String line : loreRaw) {
                lore.add(Messages.colorize(placeholderHook.setPlaceholders(player, line)));
            }
            meta.lore(lore);
        }
        if (glow) {
            meta.setEnchantmentGlintOverride(true);
        }
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);
        return item;
    }

    private String replaceInfoPlaceholders(String text, Player player, String playtime, int claimed, int total) {
        return text.replace("%player%", player.getName())
                .replace("%playtime%", playtime)
                .replace("%claimed%", String.valueOf(claimed))
                .replace("%total%", String.valueOf(total));
    }

    private String replaceRewardPlaceholders(String text, Player player, Reward reward, long remaining) {
        String moneyStr = reward.vaultMoney() == (long) reward.vaultMoney()
                ? String.valueOf((long) reward.vaultMoney())
                : String.valueOf(reward.vaultMoney());
        return text.replace("%player%", player.getName())
                .replace("%required_minutes%", String.valueOf(reward.requiredMinutes()))
                .replace("%remaining_minutes%", String.valueOf(remaining))
                .replace("%money%", moneyStr);
    }
}
