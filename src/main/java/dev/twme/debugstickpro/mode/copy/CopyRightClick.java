package dev.twme.debugstickpro.mode.copy;

import dev.twme.debugstickpro.blockdatautil.BlockDataSeparater;
import dev.twme.debugstickpro.blockdatautil.SubBlockData;
import dev.twme.debugstickpro.events.CopyModeChangingBlockEvent;
import dev.twme.debugstickpro.events.CopyModePasteBlockDataEvent;
import dev.twme.debugstickpro.hook.CoreProtectUtil;
import dev.twme.debugstickpro.playerdata.PlayerData;
import dev.twme.debugstickpro.utils.AutoCheckCanChangeUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Skull;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class CopyRightClick {
    public static void onRightClick(UUID playerUUID, PlayerData playerData, Block block) {
        Player player = Bukkit.getPlayer(playerUUID);

        if (block == null) {
            return;
        }

        CopyModePasteBlockDataEvent event = new CopyModePasteBlockDataEvent(playerUUID, block);
        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return;
        }

        if (!AutoCheckCanChangeUtil.canChange(playerUUID, block)) {
            return;
        }

        List<SubBlockData> oldSubBlockDataList = BlockDataSeparater.separate(block, playerUUID);
        List<SubBlockData> newSubBlockDataList = playerData.getCopiedSubBlockData();

        CopyModeChangingBlockEvent copyModeChangingBlockEvent = new CopyModeChangingBlockEvent(playerUUID, block, oldSubBlockDataList, newSubBlockDataList);
        Bukkit.getPluginManager().callEvent(copyModeChangingBlockEvent);

        if (copyModeChangingBlockEvent.isCancelled()) {
            return;
        }

        BlockData oldBlockData = block.getBlockData();
        BlockData newBlockData = applyCopiedData(
                oldBlockData,
                copyModeChangingBlockEvent.getOldBlockData(),
                copyModeChangingBlockEvent.getNewBlockData()
        );
        boolean pasteProfile = block.getType() == Material.PLAYER_HEAD
                && playerData.getCopiedSkullBlockPlayerProfile() != null;
        if (newBlockData.equals(oldBlockData) && !pasteProfile) {
            return;
        }

        CoreProtectUtil.logBlockBreak(player.getName(), block.getLocation(), oldBlockData);
        block.setBlockData(newBlockData, false);
        BlockState state = block.getState();
        if (pasteProfile && state instanceof Skull skull) {
            skull.setOwnerProfile(playerData.getCopiedSkullBlockPlayerProfile());
        }
        state.update(true);
        CoreProtectUtil.logBlockPlace(player.getName(), block.getLocation(), block.getBlockData());
    }

    /**
     * @return a copy of the target data with every copied property the target also has and accepts
     */
    static BlockData applyCopiedData(BlockData target, List<SubBlockData> targetProperties, List<SubBlockData> copiedProperties) {
        BlockData result = target.clone();
        for (SubBlockData targetProperty : targetProperties) {
            for (SubBlockData copiedProperty : copiedProperties) {
                if (!targetProperty.name().equals(copiedProperty.name())) {
                    continue;
                }
                try {
                    result = copiedProperty.copyTo(result);
                } catch (IllegalArgumentException ignored) {
                    // Blocks sharing a property can allow different values, e.g. an upward facing for a furnace.
                }
                break;
            }
        }
        return result;
    }
}
