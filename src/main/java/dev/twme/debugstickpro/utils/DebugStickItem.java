package dev.twme.debugstickpro.utils;

import dev.twme.debugstickpro.DebugStickPro;
import dev.twme.debugstickpro.config.ConfigFile;
import dev.twme.debugstickpro.playerdata.DebugStickMode;
import dev.twme.debugstickpro.playerdata.PlayerDataManager;
import dev.twme.debugstickpro.scheduler.PlatformScheduler;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class DebugStickItem {
    public static boolean isDebugStickItem(ItemStack item) {
        if (item == null) {
            return false;
        }
        if (item.getType() != ConfigFile.DebugStickItem.Material) {
            return false;
        }
        ItemMeta itemMeta = item.getItemMeta();
        if (itemMeta == null) {
            return false;
        }
        if (!itemMeta.getPersistentDataContainer().has(PersistentKeys.DEBUG_STICK_ITEM, PersistentDataType.STRING)) {
            return false;
        }
        return true;
    }

    public static boolean checkPlayer(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        return isDebugStickItem(item);
    }

    /**
     * Gives a player a Debug Stick, dropping it at their feet when their inventory is full.
     */
    public static void give(Player player) {
        // On Folia the target may be ticked by another region than the command sender.
        PlatformScheduler.runForPlayer(DebugStickPro.getInstance(), player, () -> {
            for (ItemStack leftover : player.getInventory().addItem(getDebugStickItem()).values()) {
                player.getWorld().dropItem(player.getLocation(), leftover);
            }
            if (player.hasPermission("debugstickpro.use") && checkPlayer(player)) {
                CustomModelDataManager.updatePlayerMode(player);
                PlayerDataManager.addPlayerToDisplayList(player.getUniqueId());
            }
        });
    }

    public static ItemStack getDebugStickItem() {
        ItemStack itemStack = new ItemStack(ConfigFile.DebugStickItem.Material);
        ItemMeta itemMeta = itemStack.getItemMeta();
        TextUtil.setDisplayName(itemMeta, net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                .deserialize(ConfigFile.DebugStickItem.DisplayName));
        TextUtil.setLore(itemMeta, ConfigFile.DebugStickItem.Lore);
        itemMeta.getPersistentDataContainer().set(PersistentKeys.DEBUG_STICK_ITEM, PersistentDataType.STRING, "debugstickpro");
        if (ConfigFile.DebugStickItem.CustomModelData.Enabled) {
            itemMeta.setCustomModelData(ConfigFile.DebugStickItem.CustomModelData.ClassicMode);
            itemMeta.getPersistentDataContainer().set(PersistentKeys.DEBUG_STICK_MODE, PersistentDataType.STRING, DebugStickMode.CLASSIC.name());
            itemStack.setItemMeta(itemMeta);
            return itemStack;
        }
        itemStack.setItemMeta(itemMeta);
        return itemStack;
    }
}
