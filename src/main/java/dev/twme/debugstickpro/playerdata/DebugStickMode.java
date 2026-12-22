package dev.twme.debugstickpro.playerdata;

import org.bukkit.permissions.Permissible;

/**
 * Debug stick modes, in the order the swap-hands key cycles through them.
 */
public enum DebugStickMode {
    CLASSIC(null),
    COPY("debugstickpro.mode.copy"),
    FREEZE("debugstickpro.mode.freeze");

    private final String permission;

    DebugStickMode(String permission) {
        this.permission = permission;
    }

    /**
     * @param permissible who wants to use this mode
     * @return true if this mode may be entered and used
     */
    public boolean isPermitted(Permissible permissible) {
        return permission == null || permissible.hasPermission(permission);
    }
}
