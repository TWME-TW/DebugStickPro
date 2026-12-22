package dev.twme.debugstickpro.listeners;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BlockPlaceEventListenerCanBuildChecker implements Listener {

    // Regions run in parallel on Folia.
    private static final Map<Location, Boolean> locationCheck = new ConcurrentHashMap<>();

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (locationCheck.containsKey(event.getBlock().getLocation())) {
            locationCheck.put(event.getBlock().getLocation(), event.isCancelled());
            event.setCancelled(true);
        }
    }

    public static boolean canBuild(Block block, UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);

        if (player == null) {
            return false;
        }

        Boolean denied;
        locationCheck.put(block.getLocation(), false);

        BlockPlaceEvent blockPlaceEvent = new BlockPlaceEvent(block, block.getState(), block, player.getInventory().getItemInMainHand(), player, true, EquipmentSlot.HAND);
        try {
            Bukkit.getPluginManager().callEvent(blockPlaceEvent);
        } finally {
            denied = locationCheck.remove(block.getLocation());
        }
        return !Boolean.TRUE.equals(denied);
    }
}
