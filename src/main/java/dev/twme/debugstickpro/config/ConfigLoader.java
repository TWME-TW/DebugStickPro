package dev.twme.debugstickpro.config;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;

import dev.twme.debugstickpro.DebugStickPro;
import dev.twme.debugstickpro.utils.Log;
import dev.twme.debugstickpro.utils.YamlDefaultMerger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class ConfigLoader {
    private final static ConfigLoader instance = new ConfigLoader();
    private File file;
    private YamlConfiguration config;
    private boolean writable;

    private ConfigLoader() {
    }

    public void load() {
        file = new File(DebugStickPro.getInstance().getDataFolder(), "config.yml");

        if (!file.exists()) {
            DebugStickPro.getInstance().saveResource("config.yml", false);
        }

        YamlConfiguration loaded = new YamlConfiguration();
        loaded.options().parseComments(true);

        writable = true;
        try {
            loaded.load(file);
        } catch (Exception e) {
            // Never write to an unreadable file, or one YAML typo would replace every setting with its default.
            writable = false;
            boolean reloading = config != null;
            Log.warning("Could not read config.yml, so " + (reloading ? "the previous settings stay active" : "default settings are used")
                    + ". Fix the file and run /dsp reload: " + e.getMessage());
            if (reloading) {
                return;
            }
            loaded = new YamlConfiguration();
        }
        config = loaded;

        YamlConfiguration defaults = loadDefaults();
        boolean changed = defaults != null && YamlDefaultMerger.addMissingValues(config, defaults);
        if (config.getInt("ConfigVersion") < DebugStickPro.CONFIG_VERSION) {
            config.set("ConfigVersion", DebugStickPro.CONFIG_VERSION);
            changed = true;
        } else if (config.getInt("ConfigVersion") > DebugStickPro.CONFIG_VERSION) {
            Log.warning("Config file is newer than this version of the plugin.");
        }
        ConfigFile.ConfigVersion = config.getInt("ConfigVersion");

        if (changed && writable) {
            Log.info("Updated config.yml with missing default values.");
            save();
        }

        loadValues();
    }

    private YamlConfiguration loadDefaults() {
        try (InputStream stream = DebugStickPro.getInstance().getResource("config.yml")) {
            if (stream == null) {
                Log.warning("Bundled config.yml not found.");
                return null;
            }

            YamlConfiguration defaults = new YamlConfiguration();
            defaults.options().parseComments(true);
            defaults.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            return defaults;
        } catch (Exception e) {
            Log.warning("Failed to load bundled config.yml: " + e.getMessage());
            return null;
        }
    }

    private void loadValues() {

        ConfigFile.Language.LangFiles.clear();
        ConfigFile.Language.LangFiles.addAll(config.getStringList("Language.LangFiles"));
        ConfigFile.Language.DefaultLanguage = config.getString("Language.DefaultLanguage", "en_US");

        ConfigFile.ActionBarDisplay.AutoToCenter = config.getBoolean("ActionBarDisplay.AutoToCenter");
        ConfigFile.ActionBarDisplay.UpdateInterval = config.getLong("ActionBarDisplay.UpdateInterval");

        ConfigFile.DebugStickItem.Material = readStickMaterial(config.getString("DebugStickItem.Material"));
        ConfigFile.DebugStickItem.DisplayName = config.getString("DebugStickItem.DisplayName");

        MiniMessage mm = MiniMessage.miniMessage();
        ArrayList<Component> lore = new ArrayList<>();
        for (String loreString : config.getStringList("DebugStickItem.Lore")) {
            lore.add(mm.deserialize(loreString).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        }
        ConfigFile.DebugStickItem.Lore = lore;
        ConfigFile.DebugStickItem.CustomModelData.Enabled = config.getBoolean("DebugStickItem.CustomModelData.Enabled");
        ConfigFile.DebugStickItem.CustomModelData.ClassicMode = config.getInt("DebugStickItem.CustomModelData.ClassicMode");
        ConfigFile.DebugStickItem.CustomModelData.CopyMode = config.getInt("DebugStickItem.CustomModelData.CopyMode");
        ConfigFile.DebugStickItem.CustomModelData.FreezeMode = config.getInt("DebugStickItem.CustomModelData.FreezeMode");

        ConfigFile.WhitelistWorlds.Enabled = config.getBoolean("WhitelistWorlds.Enabled");
        ConfigFile.WhitelistWorlds.Worlds = new HashSet<>(config.getStringList("WhitelistWorlds.Worlds"));

        ConfigFile.BlacklistWorlds.Enabled = config.getBoolean("BlacklistWorlds.Enabled");
        ConfigFile.BlacklistWorlds.Worlds = new HashSet<>(config.getStringList("BlacklistWorlds.Worlds"));

        ConfigFile.AutoRegionProtection.Enabled = config.getBoolean("AutoRegionProtection.Enabled");

        ConfigFile.BlockFilter.Whitelist.Enabled = config.getBoolean("BlockFilter.Whitelist.Enabled");
        ConfigFile.BlockFilter.Whitelist.Blocks = new HashSet<>(config.getStringList("BlockFilter.Whitelist.Blocks"));
        ConfigFile.BlockFilter.Blacklist.Enabled = config.getBoolean("BlockFilter.Blacklist.Enabled");
        ConfigFile.BlockFilter.Blacklist.Blocks = new HashSet<>(config.getStringList("BlockFilter.Blacklist.Blocks"));

        ConfigFile.BlockDataFilter.Whitelist.Enabled = config.getBoolean("BlockDataFilter.Whitelist.Enabled");
        ConfigFile.BlockDataFilter.Whitelist.Whitelist = new HashSet<>(config.getStringList("BlockDataFilter.Whitelist.Whitelist"));
        ConfigFile.BlockDataFilter.Blacklist.Enabled = config.getBoolean("BlockDataFilter.Blacklist.Enabled");
        ConfigFile.BlockDataFilter.Blacklist.Blacklist = new HashSet<>(config.getStringList("BlockDataFilter.Blacklist.Blacklist"));
        ConfigFile.BlockDataFilter.AllowUnsafeBisectedData = config.getBoolean("BlockDataFilter.AllowUnsafeBisectedData");

        ConfigFile.ModeSetting.ClassicMode.ClearSelectedDataTypeWhenModeChange = config.getBoolean("ModeSetting.ClassicMode.ClearSelectedDataTypeWhenModeChange");
        ConfigFile.ModeSetting.CopyMode.ClearStoredDataWhenModeChange = config.getBoolean("ModeSetting.CopyMode.ClearStoredDataWhenModeChange");
        ConfigFile.ModeSetting.FreezeMode.UnfreezeAllBlockWhenModeChange = config.getBoolean("ModeSetting.FreezeMode.UnfreezeAllBlockWhenModeChange");

    }

    private static Material readStickMaterial(String name) {
        Material material = name == null ? null : Material.matchMaterial(name);
        if (material == null || material.isAir() || !material.isItem()) {
            Log.warning("DebugStickItem.Material is not a valid item: " + name + ". Using BLAZE_ROD instead.");
            return Material.BLAZE_ROD;
        }
        return material;
    }

    public void save() {
        if (!writable) {
            return;
        }
        try {
            config.save(file);
        } catch (Exception e) {
            Log.warning(e.getMessage());
        }
    }

    public void set(String path, Object value) {
        config.set(path, value);
        save();
        loadValues();
    }

    public static ConfigLoader getInstance() {
        return instance;
    }
}
