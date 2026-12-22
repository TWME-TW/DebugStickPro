package dev.twme.debugstickpro.mode.copy;

import java.util.ArrayList;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Skull;
import org.bukkit.entity.Player;

import dev.twme.debugstickpro.blockdatautil.BlockDataSeparater;
import dev.twme.debugstickpro.blockdatautil.SubBlockData;
import dev.twme.debugstickpro.events.CopyModeCopyBlockDataEvent;
import dev.twme.debugstickpro.playerdata.PlayerData;
import dev.twme.debugstickpro.playerdata.PlayerDataManager;
import dev.twme.debugstickpro.utils.AutoCheckCanChangeUtil;

public class CopyLeftClick {
    public static void onLeftClick(UUID playerUUID, PlayerData playerData, Block block) {
        Player player = Bukkit.getPlayer(playerUUID);

        if (block == null) {
            return;
        }

        CopyModeCopyBlockDataEvent event = new CopyModeCopyBlockDataEvent(playerUUID, block);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        if (!AutoCheckCanChangeUtil.canChange(playerUUID, block)) {
            return;
        }

        ArrayList<SubBlockData> subBlockDataList = BlockDataSeparater.separate(block, playerUUID);
        playerData.setCopiedSubBlockData(subBlockDataList);

        // Forget the previous head first, so a head without an owner does not keep an older profile.
        playerData.removePlayerProfile();
        if (block.getType() == Material.PLAYER_HEAD && block.getState() instanceof Skull skull && skull.hasOwner()) {
            playerData.setCopiedSkullBlockPlayerProfile(skull.getOwnerProfile());
        }
        PlayerDataManager.setPlayerData(playerUUID, playerData);
    }
}
