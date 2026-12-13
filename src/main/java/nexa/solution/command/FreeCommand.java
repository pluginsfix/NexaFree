package nexa.solution.command;

import nexa.solution.config.Messages;
import nexa.solution.menu.MenuManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class FreeCommand implements CommandExecutor {

    private final MenuManager menuManager;
    private final Messages messages;

    public FreeCommand(MenuManager menuManager, Messages messages) {
        this.menuManager = menuManager;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "only-players");
            return true;
        }
        if (!player.hasPermission("nexafree.use")) {
            messages.send(player, "no-permission");
            return true;
        }
        menuManager.open(player);
        return true;
    }
}
