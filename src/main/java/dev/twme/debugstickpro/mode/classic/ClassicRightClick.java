package dev.twme.debugstickpro.mode.classic;

import dev.twme.debugstickpro.blockdatautil.BlockDataSeparater;
import dev.twme.debugstickpro.blockdatautil.SubBlockData;
import dev.twme.debugstickpro.events.ClassicModeBlockBlockDataChangingEvent;
import dev.twme.debugstickpro.events.ClassicModeChangedBlockEvent;
import dev.twme.debugstickpro.events.ClassicModeChangingBlockEvent;
import dev.twme.debugstickpro.hook.CoreProtectUtil;
import dev.twme.debugstickpro.playerdata.PlayerData;
import dev.twme.debugstickpro.utils.AutoCheckCanChangeUtil;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.UUID;

public class ClassicRightClick {
    public static void changeSelectedSubBlockDataValue(UUID playerUUID, PlayerData playerData, Block block) {

        Player player = Bukkit.getPlayer(playerUUID);

        if (block == null) {
            return;
        }

        ClassicModeChangingBlockEvent event = new ClassicModeChangingBlockEvent(playerUUID, block);
        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return;
        }

        if (!AutoCheckCanChangeUtil.canChange(playerUUID, block)) {
            return;
        }

        ArrayList<SubBlockData> subBlockDataList = BlockDataSeparater.separate(block, playerUUID);

        if (subBlockDataList.isEmpty()) {
            return;
        }

        if (playerData.getSelectedSubBlockDataType() == null) {
            playerData.setSelectedSubBlockDayaType(subBlockDataList.get(0).name());
        }

        boolean hasIsUsingType = false;

        SubBlockData selectedSubBlockData = null;

        // TODO: 調整邏輯

        // 將與玩家原本相同類型的 SubBlockData 類型設為 True
        for (SubBlockData subBlockData : subBlockDataList) {
            if (subBlockData.name().equals(playerData.getSelectedSubBlockDataType())) {
                selectedSubBlockData = subBlockData;
                hasIsUsingType = true;
                break;
            }
        }

        if (!hasIsUsingType) {
            selectedSubBlockData = subBlockDataList.get(0);
        }

        BlockData oldBlockData = block.getBlockData();
        SubBlockData changedData = player.isSneaking()
                ? selectedSubBlockData.previousData()
                : selectedSubBlockData.nextData();

        ClassicModeBlockBlockDataChangingEvent changingEvent = new ClassicModeBlockBlockDataChangingEvent(
                playerUUID, block, block.getBlockData(), changedData.getBlockData());
        Bukkit.getPluginManager().callEvent(changingEvent);
        if (changingEvent.isCancelled()) {
            return;
        }

        CoreProtectUtil.logBlockBreak(player.getName(), block.getLocation(), oldBlockData);
        block.setBlockData(changingEvent.getNewBlockData(), false);
        block.getState().update();
        CoreProtectUtil.logBlockPlace(player.getName(), block.getLocation(), block.getBlockData());

        callClassicModeChangedBlockEvent(playerUUID, block);
    }

    private static void callClassicModeChangedBlockEvent(UUID playerUUID, Block block) {
        ClassicModeChangedBlockEvent event = new ClassicModeChangedBlockEvent(playerUUID, block);
        Bukkit.getPluginManager().callEvent(event);
    }
}
