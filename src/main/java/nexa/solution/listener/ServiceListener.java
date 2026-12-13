package nexa.solution.listener;

import net.milkbowl.vault.economy.Economy;
import nexa.solution.hook.VaultHook;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServiceRegisterEvent;

public final class ServiceListener implements Listener {

    private final VaultHook vaultHook;

    public ServiceListener(VaultHook vaultHook) {
        this.vaultHook = vaultHook;
    }

    @EventHandler
    public void onServiceRegister(ServiceRegisterEvent event) {
        if (event.getProvider().getService().equals(Economy.class)) {
            vaultHook.refresh();
        }
    }
}
