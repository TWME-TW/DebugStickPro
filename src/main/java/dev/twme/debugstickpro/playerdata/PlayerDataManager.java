package dev.twme.debugstickpro.playerdata;

import dev.twme.debugstickpro.display.ActionbarUtil;
import dev.twme.debugstickpro.events.PlayerChangeDebugStickModeEvent;
import dev.twme.debugstickpro.mode.classic.ClassicLeftClick;
import dev.twme.debugstickpro.mode.classic.ClassicRightClick;
import dev.twme.debugstickpro.mode.copy.CopyLeftClick;
import dev.twme.debugstickpro.mode.copy.CopyRightClick;
import dev.twme.debugstickpro.mode.freeze.FreezeLeftClick;
import dev.twme.debugstickpro.mode.freeze.FreezeRightClick;
import dev.twme.debugstickpro.utils.CustomModelDataManager;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Player data manager
 */
public class PlayerDataManager {

    /**
     * player data map
     */
    private static final ConcurrentHashMap<UUID, PlayerData> playerDataMap = new ConcurrentHashMap<>();

    /**
     * player enable display set
     */
    private static final Set<UUID> playerEnableDisplaySet = ConcurrentHashMap.newKeySet();

    /**
     * set player data
     *
     * @param uuid player UUID
     * @param playerData player data
     */
    public static void setPlayerData(UUID uuid, PlayerData playerData) {
        playerDataMap.put(uuid, playerData);
    }

    /**
     * get player data
     *
     * @param uuid player UUID
     * @return player data
     */
    public static PlayerData getPlayerData(UUID uuid) {
        return playerDataMap.get(uuid);
    }

    /**
     * get player data or create it if it is missing
     *
     * @param uuid player UUID
     * @return player data
     */
    public static PlayerData getOrCreatePlayerData(UUID uuid) {
        return playerDataMap.computeIfAbsent(uuid, ignored -> new PlayerData());
    }

    /**
     * remove player data
     *
     * @param uuid player UUID
     */
    public static void removePlayerData(UUID uuid) {
        playerDataMap.remove(uuid);
    }

    /**
     * add player to display list
     *
     * @param uuid player UUID
     */
    public static void addPlayerToDisplayList(UUID uuid) {
        playerEnableDisplaySet.add(uuid);
    }

    /**
     * remove player from display list
     *
     * @param uuid player UUID
     */
    public static void removePlayerFromDisplayList(UUID uuid) {
        playerEnableDisplaySet.remove(uuid);
        ActionbarUtil.removeActionBar(uuid);
    }

    /**
     * get display set
     *
     * @return display set
     */
    public static Set<UUID> getDisplaySetSnapshot() {
        return Set.copyOf(playerEnableDisplaySet);
    }

    /**
     * switch to next debug stick mode
     *
     * @param uuid player UUID
     */
    public static void nextDebugStickMode(UUID uuid) {

        Player player = Bukkit.getPlayer(uuid);

        if (player == null) {
            return;
        }

        if (player.isSneaking()) {
            previousDebugStickMode(uuid);
            return;
        }

        cycleDebugStickMode(player, 1);
    }

    /**
     * switch to previous debug stick mode
     *
     * @param uuid player UUID
     */
    public static void previousDebugStickMode(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            cycleDebugStickMode(player, -1);
        }
    }

    private static void cycleDebugStickMode(Player player, int step) {
        UUID uuid = player.getUniqueId();
        PlayerData playerData = getOrCreatePlayerData(uuid);
        DebugStickMode previousMode = playerData.getDebugStickMode();
        DebugStickMode[] modes = DebugStickMode.values();

        DebugStickMode newMode = previousMode;
        do {
            newMode = modes[Math.floorMod(newMode.ordinal() + step, modes.length)];
        } while (newMode != previousMode && !newMode.isPermitted(player));

        if (newMode == previousMode) {
            return;
        }

        ActionbarUtil.removeActionBar(uuid);
        if (modeChangeEventCancelled(uuid, previousMode, newMode)) {
            return;
        }
        playerData.setDebugStickMode(newMode);
        CustomModelDataManager.updateItem(player, newMode);
    }

    /**
     * get the data of a player, falling back to classic mode when the permission of the current mode was revoked
     *
     * @param player player
     * @return player data
     */
    public static PlayerData getPermittedPlayerData(Player player) {
        PlayerData playerData = getOrCreatePlayerData(player.getUniqueId());
        if (!playerData.getDebugStickMode().isPermitted(player)) {
            playerData.setDebugStickMode(DebugStickMode.CLASSIC);
        }
        return playerData;
    }

    /**
     * debug stick mode change event
     *
     * @param playerUUID player UUID
     * @param previousMode previous debug stick mode
     * @param newMode new debug stick mode
     * @return true if the event is cancelled
     */
    public static boolean modeChangeEventCancelled(UUID playerUUID, DebugStickMode previousMode, DebugStickMode newMode) {
        PlayerChangeDebugStickModeEvent event = new PlayerChangeDebugStickModeEvent(playerUUID, previousMode, newMode);
        Bukkit.getPluginManager().callEvent(event);

        return event.isCancelled();
    }

    /**
     * player left click
     *
     * @param uuid player UUID
     * @param targetBlock interaction target, or null when no block was targeted
     */
    public static void playerLeftClick(UUID uuid, Block targetBlock) {

        Player player = Bukkit.getPlayer(uuid);
        if (player == null) {
            return;
        }
        PlayerData playerData = getPermittedPlayerData(player);
        // The stick may have reached the main hand without a slot change, e.g. from the inventory screen.
        addPlayerToDisplayList(uuid);

        switch (playerData.getDebugStickMode()) {
            case CLASSIC:
                ClassicLeftClick.changeSelectedSubBlockType(uuid, playerData, targetBlock);
                break;
            case COPY:
                CopyLeftClick.onLeftClick(uuid, playerData, targetBlock);
                break;
            case FREEZE:
                FreezeLeftClick.onLeftClick(uuid);
                break;
        }
    }

    /**
     * player right click
     *
     * @param uuid player UUID
     * @param action click action
     * @param targetBlock interaction target, or null when no block was targeted
     * @param clickedBlock clicked block
     * @param clickedFace clicked face
     */
    public static void playerRightClick(UUID uuid, Action action, Block targetBlock, Block clickedBlock, BlockFace clickedFace) {

        Player player = Bukkit.getPlayer(uuid);
        if (player == null) {
            return;
        }
        PlayerData playerData = getPermittedPlayerData(player);
        // The stick may have reached the main hand without a slot change, e.g. from the inventory screen.
        addPlayerToDisplayList(uuid);

        switch (playerData.getDebugStickMode()) {
            case CLASSIC:
                ClassicRightClick.changeSelectedSubBlockDataValue(uuid, playerData, targetBlock);
                break;
            case COPY:
                CopyRightClick.onRightClick(uuid, playerData, targetBlock);
                break;
            case FREEZE:
                FreezeRightClick.onRightClick(uuid, action, clickedBlock);
                break;
        }
    }
}
