package dev.twme.debugstickpro.hook;

import net.coreprotect.CoreProtect;
import net.coreprotect.CoreProtectAPI;
import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.plugin.Plugin;

import static org.bukkit.Bukkit.getServer;

public class CoreProtectUtil {
    private static CoreProtectAPI coreProtectAPI;
    private static boolean isCoreProtectLoaded = false;

    public static boolean initCoreProtect() {
        isCoreProtectLoaded = false;
        try {
            Plugin plugin = getServer().getPluginManager().getPlugin("CoreProtect");
            if (!(plugin instanceof CoreProtect coreProtect)) {
                return false;
            }

            CoreProtectAPI api = coreProtect.getAPI();
            if (api == null || !api.isEnabled() || api.APIVersion() < 9) {
                return false;
            }

            coreProtectAPI = api;
            isCoreProtectLoaded = true;
            return true;
        } catch (LinkageError e) {
            // CoreProtect is not installed, so its classes are missing.
            return false;
        }
    }

    public static CoreProtectAPI getCoreProtectAPI() {
        return coreProtectAPI;
    }

    public static void logBlockPlace(String playerName, Location location, BlockData blockData) {
        if (isCoreProtectLoaded) {
            coreProtectAPI.logPlacement(playerName, location, blockData.getMaterial(), blockData);
        }
    }

    public static void logBlockBreak(String playerName, Location location, BlockData blockData) {
        if (isCoreProtectLoaded) {
            coreProtectAPI.logRemoval(playerName, location, blockData.getMaterial(), blockData);
        }
    }
}
