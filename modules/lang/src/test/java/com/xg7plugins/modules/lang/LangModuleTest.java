package com.xg7plugins.modules.lang;

import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.PluginMetadata;
import com.xg7plugins.api.utils.PluginLogger;
import com.xg7plugins.modules.lang.player.PlayerData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class LangModuleTest {

    @TempDir
    Path dataFolder;

    private TestPlugin plugin;

    @BeforeEach
    void setUp() throws Exception {
        plugin = new TestPlugin(dataFolder.toFile());

        Files.createDirectories(dataFolder.resolve("langs"));
        Files.write(dataFolder.resolve("langs/en.yml"), Arrays.asList(
                "locale: en_US",
                "greeting: \"Hello %player%\"",
                "list:",
                "  - one",
                "  - two",
                "commands:",
                "  test:",
                "    description: \"Test command\"",
                "    aliases:",
                "      - t"
        ));
    }

    @Test
    void loadsLangAndReturnsValuesWithFallback() {
        LangManager manager = new LangManager(plugin);
        manager.loadLang(plugin, "en");

        assertTrue(manager.hasLang(plugin, "en"));
        assertTrue(manager.hasLang("TestPlugin:en"));
        assertTrue(manager.getLangs().containsKey("TestPlugin:en"));

        Lang lang = manager.getLang(plugin, "en");
        assertEquals("Hello %player%", lang.get("greeting"));
        assertEquals(Arrays.asList("one", "two"), lang.getList("list"));
        assertTrue(lang.has("commands.test.description"));
        assertEquals("Test command", lang.get("commands.test.description"));
        assertEquals(Arrays.asList("t"), lang.getList("commands.test.aliases"));
        assertFalse(lang.has("missing.path"));

        String fallback = lang.get("missing.path");
        assertTrue(fallback.contains("missing.path"));
        assertTrue(fallback.contains("en"));
        assertTrue(fallback.contains("TestPlugin"));
    }

    @Test
    void fallsBackToMainLanguageForUnknownLanguage() {
        LangManager manager = new LangManager(plugin);
        manager.loadLang(plugin, "en");

        Lang lang = manager.getLang(plugin, "unknown");
        assertEquals("en", lang.getLangId());
        assertEquals("Hello %player%", lang.get("greeting"));
    }

    @Test
    void normalizesAndValidatesLangIds() {
        assertEquals("pt_br", LangManager.normalizeLangId(" PT_BR "));
        assertEquals("en", LangManager.normalizeLangId("EN"));
        assertNull(LangManager.normalizeLangId("../config"));
        assertNull(LangManager.normalizeLangId(""));
        assertNull(LangManager.normalizeLangId(null));
    }

    @Test
    void playerDataKeepsItsIdentifier() {
        UUID id = UUID.randomUUID();
        PlayerData data = new PlayerData(id, "en");

        assertEquals(id, data.getID());
        assertEquals(id, data.getPlayerId());
        assertEquals("en", data.getLangId());
    }

    private static final class TestPlugin implements Plugin {

        private final File folder;
        private final PluginLogger logger;
        private boolean enabled;

        private TestPlugin(File folder) {
            this.folder = folder;
            this.logger = new PluginLogger(this, Logger.getLogger("lang-test-" + System.nanoTime()));
            this.logger.setLoggingEnabled(false);
        }

        @Override
        public String id() {
            return "TestPlugin";
        }

        @Override
        public PluginMetadata getMetadata() {
            return null;
        }

        @Override
        public Platform getPlatform() {
            return null;
        }

        @Override
        public Object getHandle() {
            return this;
        }

        @Override
        public PluginLogger getPluginLogger() {
            return logger;
        }

        @Override
        public File getDataFolder() {
            return folder;
        }

        @Override
        public InputStream getResource(String name) {
            return null;
        }

        @Override
        public void saveResource(String path, boolean replace) {
        }

        @Override
        public CommandManager getCommandManager() {
            return null;
        }

        @Override
        public void setPluginEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        @Override
        public boolean isPluginEnabled() {
            return enabled;
        }
    }
}
