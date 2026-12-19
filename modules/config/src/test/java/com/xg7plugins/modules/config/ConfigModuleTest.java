package com.xg7plugins.modules.config;

import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.PluginMetadata;
import com.xg7plugins.api.utils.PluginLogger;
import com.xg7plugins.api.utils.time.Time;
import com.xg7plugins.modules.config.file.ConfigFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigModuleTest {

    @TempDir
    Path dataFolder;

    @Test
    void loadsSavesAndMigratesConfig() throws Exception {
        TestPlugin plugin = new TestPlugin(dataFolder.toFile());

        ConfigFile config = new ConfigFile(plugin, "test-config");
        assertEquals("default", config.root().get("name", String.class));
        assertEquals(42, config.root().get("nested.value", int.class));
        assertEquals(Time.seconds(5), config.root().getTime("timeout"));
        assertEquals(2, config.root().getList("list", String.class).orElseThrow(RuntimeException::new).size());

        config.root().set("nested.value", 99);
        config.save();

        ConfigFile reloaded = new ConfigFile(plugin, "test-config");
        assertEquals(99, reloaded.root().get("nested.value", int.class));

        File file = new File(dataFolder.toFile(), "test-config.yml");
        Files.write(file.toPath(), ("config-version: 1\n"
                + "name: custom\n"
                + "timeout: 10s\n"
                + "nested:\n"
                + "  value: 7\n").getBytes(StandardCharsets.UTF_8));

        ConfigFile migrated = new ConfigFile(plugin, "test-config");
        assertEquals(2, migrated.root().get("config-version", int.class));
        assertEquals("custom", migrated.root().get("name", String.class));
        assertEquals(Time.seconds(10), migrated.root().getTime("timeout"));
        assertEquals(7, migrated.root().get("nested.value", int.class));
        assertEquals("hello", migrated.root().get("nested.new-key", String.class));
        assertEquals(2, migrated.root().getList("list", String.class).orElseThrow(RuntimeException::new).size());
        assertTrue(new File(dataFolder.toFile(), "test-config-old.yml").exists());
    }

    private static final class TestPlugin implements Plugin {

        private final File folder;
        private boolean enabled;

        private TestPlugin(File folder) {
            this.folder = folder;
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
        public File getDataFolder() {
            return folder;
        }

        @Override
        public Object getHandle() {
            return this;
        }

        @Override
        public InputStream getResource(String name) {
            return getClass().getClassLoader().getResourceAsStream(name);
        }

        @Override
        public void saveResource(String path, boolean replace) {
            File out = new File(folder, path);
            if (out.exists() && !replace) return;
            try (InputStream in = getResource(path)) {
                if (in == null) return;
                out.getParentFile().mkdirs();
                Files.copy(in, out.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public PluginLogger getPluginLogger() {
            return null;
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
