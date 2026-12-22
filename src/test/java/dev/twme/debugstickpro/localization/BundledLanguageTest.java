package dev.twme.debugstickpro.localization;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertTrue;

public class BundledLanguageTest {
    @Test
    public void everyPropertyNameIsTranslated() throws Exception {
        for (String locale : new String[]{"en_US", "zh_TW"}) {
            YamlConfiguration lang = new YamlConfiguration();
            try (InputStreamReader reader = new InputStreamReader(
                    BundledLanguageTest.class.getResourceAsStream("/lang/" + locale + ".yml"), StandardCharsets.UTF_8)) {
                lang.load(reader);
            }
            for (Field field : Lang.DataKeyName.class.getFields()) {
                String key = (String) field.get(null);
                assertTrue(key + " is missing in " + locale + ".yml", lang.isString(key));
            }
        }
    }
}
