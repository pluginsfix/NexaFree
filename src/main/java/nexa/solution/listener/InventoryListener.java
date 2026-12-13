package nexa.solution.listener;

import nexa.solution.manager.RewardManager;
import nexa.solution.menu.MenuHolder;
import nexa.solution.menu.MenuManager;
import nexa.solution.model.Reward;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public final class InventoryListener implements Listener {

    private final RewardManager rewardManager;
    private final MenuManager menuManager;

    public InventoryListener(RewardManager rewardManager, MenuManager menuManager) {
        this.rewardManager = rewardManager;
        this.menuManager = menuManager;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MenuHolder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(event.getInventory())) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        int slot = event.getSlot();
        if (slot == menuManager.getCloseSlot()) {
            player.closeInventory();
            return;
        }
        Reward reward = rewardManager.getRewardBySlot(slot);
        if (reward != null && rewardManager.claim(player, reward)) {
            menuManager.open(player);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof MenuHolder) {
            event.setCancelled(true);
        }
    }
}
