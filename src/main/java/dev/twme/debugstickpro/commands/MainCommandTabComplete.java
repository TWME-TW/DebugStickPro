package dev.twme.debugstickpro.commands;

import dev.twme.debugstickpro.playerdata.DebugStickMode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainCommandTabComplete implements TabCompleter {
    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] args) {
        List<String> candidates = new ArrayList<>();
        boolean canChangeMode = commandSender instanceof Player && commandSender.hasPermission("debugstickpro.mode");

        if (args.length == 1) {
            for (String subCommand : List.of("help", "reload", "give")) {
                if (commandSender.hasPermission("debugstickpro." + subCommand)) {
                    candidates.add(subCommand);
                }
            }
            if (canChangeMode) {
                candidates.add("mode");
            }
        } else if (args.length == 2) {
            if ("give".equalsIgnoreCase(args[0]) && commandSender.hasPermission("debugstickpro.give")) {
                // Let the server suggest online player names.
                return null;
            }
            if ("mode".equalsIgnoreCase(args[0]) && canChangeMode) {
                for (DebugStickMode mode : DebugStickMode.values()) {
                    if (mode.isPermitted(commandSender)) {
                        candidates.add(mode.name().toLowerCase(Locale.ROOT));
                    }
                }
            }
        } else {
            return List.of();
        }

        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        candidates.removeIf(candidate -> !candidate.startsWith(prefix));
        return candidates;
    }
}
