package dev.twme.debugstickpro.listeners;

import dev.twme.debugstickpro.localization.PlayerLanguageManager;
import dev.twme.debugstickpro.localization.PlayerLocaleResolver;
import dev.twme.debugstickpro.playerdata.PlayerData;
import dev.twme.debugstickpro.playerdata.PlayerDataManager;
import dev.twme.debugstickpro.utils.CustomModelDataManager;
import dev.twme.debugstickpro.utils.DebugStickItem;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class PlayerJoinListener implements Listener {
    @EventHandler
    public void onPlayerJoinEvent(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        PlayerLanguageManager.setPlayerLocale(player.getUniqueId(), PlayerLocaleResolver.resolve(player));

        UUID playerUUID = event.getPlayer().getUniqueId();
        PlayerDataManager.setPlayerData(playerUUID, new PlayerData());

        if (!player.hasPermission("debugstickpro.use")) {
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();

        if (DebugStickItem.isDebugStickItem(item)) {
            CustomModelDataManager.updatePlayerMode(player, item);
            PlayerDataManager.addPlayerToDisplayList(playerUUID);
        }
    }
}
