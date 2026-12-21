package com.xg7plugins.api.dependency;

import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.module.ModuleManager;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.PluginMetadata;
import com.xg7plugins.api.server.MinecraftVersion;
import com.xg7plugins.api.utils.PluginLogger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class DependencyManagerTest {

    @TempDir
    Path dataFolder;

    private DependencyManager manager;
    private RecordingPluginHandler handler;
    private TestPlugin plugin;

    @BeforeEach
    void setUp() {
        handler = new RecordingPluginHandler(dataFolder.resolve("plugins").toFile());
        manager = new DependencyManager(
                handler,
                MinecraftVersion.of("1.21.1", 767),
                dataFolder.toFile()
        );
        plugin = new TestPlugin(dataFolder.toFile());
    }

    @Test
    void ofClassSkipsDownloadWhenClassAlreadyPresent() {
        LibraryDependency dep = LibraryDependency.ofClass(
                "java-lang",
                "https://example.invalid/never.jar",
                "java.lang.String",
                true
        );

        assertTrue(manager.loadLibraries(plugin, Collections.singletonList(dep)));
        assertTrue(manager.isLibraryLoaded("java-lang"));
        assertTrue(handler.loadLibraryCalls.isEmpty(), "should not download when class exists");
    }

    @Test
    void requiredLibraryWithoutClassAndWithoutUrlFails() {
        LibraryDependency dep = LibraryDependency.ofClass(
                "missing-lib",
                null,
                "com.example.DoesNotExistAtAll",
                true
        );

        assertFalse(manager.loadLibraries(plugin, Collections.singletonList(dep)));
        assertFalse(manager.isLibraryLoaded("missing-lib"));
    }

    @Test
    void optionalLibraryFailureDoesNotFailLoadLibraries() {
        LibraryDependency optional = LibraryDependency.ofClass(
                "optional-missing",
                null,
                "com.example.AlsoMissing",
                false
        );
        LibraryDependency requiredPresent = LibraryDependency.ofClass(
                "present",
                null,
                "java.lang.Object",
                true
        );

        assertTrue(manager.loadLibraries(plugin, Arrays.asList(optional, requiredPresent)));
        assertFalse(manager.isLibraryLoaded("optional-missing"));
        assertTrue(manager.isLibraryLoaded("present"));
    }

    @Test
    void requiredLibraryFailureFailsWholeLoad() {
        LibraryDependency ok = LibraryDependency.ofClass(
                "ok",
                null,
                "java.lang.Integer",
                true
        );
        LibraryDependency bad = LibraryDependency.ofClass(
                "bad",
                null,
                "com.example.MissingRequired",
                true
        );

        assertFalse(manager.loadLibraries(plugin, Arrays.asList(ok, bad)));
        assertTrue(manager.isLibraryLoaded("ok"));
        assertFalse(manager.isLibraryLoaded("bad"));
    }

    @Test
    void emptyOrNullDependencyListReturnsTrue() {
        assertTrue(manager.loadLibraries(plugin, null));
        assertTrue(manager.loadLibraries(plugin, Collections.emptyList()));
        assertTrue(manager.loadPlugins(plugin, null));
        assertTrue(manager.loadPlugins(plugin, Collections.emptyList()));
    }

    @Test
    void loadPluginNativePresentWithoutUrlSucceeds() {
        handler.nativeLoaded.add("AlreadyThere");

        PluginDependency dep = PluginDependency.of("AlreadyThere", true);
        assertTrue(manager.loadPlugins(plugin, Collections.singletonList(dep)));
        assertTrue(manager.isPluginLoaded("AlreadyThere"));
    }

    @Test
    void requiredPluginMissingWithoutUrlFails() {
        PluginDependency dep = PluginDependency.of("NotInstalled", true);
        assertFalse(manager.loadPlugins(plugin, Collections.singletonList(dep)));
    }

    @Test
    void optionalPluginMissingDoesNotFailLoad() {
        PluginDependency optional = PluginDependency.of("OptionalGone", false);
        assertTrue(manager.loadPlugins(plugin, Collections.singletonList(optional)));
        assertFalse(manager.isPluginLoaded("OptionalGone"));
    }

    @Test
    void fakeModuleLoadsRequiredLibsBeforeOnEnable() {
        CorePlugin core = startCore();
        try {
            AtomicBoolean depsLoadedWhenEnabled = new AtomicBoolean(false);
            AtomicBoolean enabled = new AtomicBoolean(false);

            FakeModule module = new FakeModule(
                    Arrays.asList(
                            LibraryDependency.ofClass(
                                    "fake-present",
                                    null,
                                    "java.lang.String",
                                    true
                            ),
                            LibraryDependency.ofClass(
                                    "fake-optional-missing",
                                    null,
                                    "com.example.OptionalGoneForever",
                                    false
                            )
                    ),
                    () -> {
                        depsLoadedWhenEnabled.set(
                                core.getDependencyManager().isLibraryLoaded("fake-present")
                        );
                        enabled.set(true);
                    }
            );

            core.getModuleManager().registerModules(module);

            assertTrue(enabled.get(), "module should be enabled");
            assertTrue(depsLoadedWhenEnabled.get(), "required libs must load before onEnable");
            assertTrue(core.getModuleManager().isEnabled(FakeModule.ID));
        } finally {
            stopCore(core);
        }
    }

    @Test
    void fakeModuleMissingRequiredLibraryFailsAndSkipsOnEnable() {
        CorePlugin core = startCore();
        try {
            AtomicBoolean enabled = new AtomicBoolean(false);

            FakeModule module = new FakeModule(
                    Collections.singletonList(LibraryDependency.ofClass(
                            "fake-required-missing",
                            null,
                            "com.example.NeverEverExists",
                            true
                    )),
                    () -> enabled.set(true)
            );

            core.getModuleManager().registerModules(module);

            assertFalse(enabled.get(), "onEnable must not run when required lib fails");
            assertFalse(core.getModuleManager().isEnabled(FakeModule.ID),
                    "module state should not be ENABLED");
        } finally {
            stopCore(core);
        }
    }

    @Test
    void fakeModuleOptionalFailureStillEnables() {
        CorePlugin core = startCore();
        try {
            AtomicBoolean enabled = new AtomicBoolean(false);

            FakeModule module = new FakeModule(
                    Collections.singletonList(LibraryDependency.ofClass(
                            "fake-optional-only",
                            null,
                            "com.example.OptionalButGone",
                            false
                    )),
                    () -> enabled.set(true)
            );

            core.getModuleManager().registerModules(module);

            assertTrue(enabled.get(), "optional lib failure must not block enable");
            assertTrue(core.getModuleManager().isEnabled(FakeModule.ID));
        } finally {
            stopCore(core);
        }
    }

    @Test
    void realModuleStyleDeclarationsUseOfClass() {
        // Mirrors how CacheModule/JsonModule/DatabaseModule declare deps
        LibraryDependency caffeine = LibraryDependency.ofClass(
                "caffeine",
                "https://repo1.maven.org/maven2/com/github/ben-manes/caffeine/caffeine/2.9.3/caffeine-2.9.3.jar",
                "com.github.benmanes.caffeine.cache.Caffeine",
                true
        );
        assertEquals("caffeine", caffeine.getId());
        assertTrue(caffeine.isRequired());
        assertEquals("com.github.benmanes.caffeine.cache.Caffeine", caffeine.getTestClass());

        // Class present on test classpath (gson via core-api) → no download needed
        LibraryDependency gson = LibraryDependency.ofClass(
                "gson",
                "https://example.invalid/gson.jar",
                "com.google.gson.Gson",
                true
        );
        assertTrue(manager.loadLibraries(plugin, Collections.singletonList(gson)));
        assertTrue(manager.isLibraryLoaded("gson"));
        assertTrue(handler.loadLibraryCalls.isEmpty());
    }

    private CorePlugin startCore() {
        TestPlugin host = new TestPlugin(dataFolder.toFile());
        FakePlatform platform = new FakePlatform(
                new RecordingPluginHandler(dataFolder.resolve("plugins").toFile()),
                MinecraftVersion.of("1.21.1", 767)
        );
        CorePlugin.initialize(platform, host);
        return CorePlugin.get();
    }

    private void stopCore(CorePlugin core) {
        CorePlugin.shutdown(core.getHost());
    }

    private static final class FakeModule implements Module {
        static final String ID = "fake-dep-module";

        private final List<LibraryDependency> libs;
        private final Runnable onEnableAction;

        FakeModule(List<LibraryDependency> libs, Runnable onEnableAction) {
            this.libs = libs;
            this.onEnableAction = onEnableAction;
        }

        @Override
        public String getId() {
            return ID;
        }

        @Override
        public List<LibraryDependency> getLibraryDependencies() {
            return libs;
        }

        @Override
        public void onEnable(CorePlugin core) {
            onEnableAction.run();
        }
    }

    private static final class RecordingPluginHandler implements PlatformPluginHandler {
        final Set<String> nativeLoaded = new HashSet<>();
        final List<File> loadLibraryCalls = new ArrayList<>();
        private final File pluginsFolder;

        RecordingPluginHandler(File pluginsFolder) {
            this.pluginsFolder = pluginsFolder;
        }

        @Override
        public Optional<File> getPluginsFolder() {
            return Optional.of(pluginsFolder);
        }

        @Override
        public boolean loadNativePlugin(File jarFile) {
            nativeLoaded.add(jarFile.getName().replace(".jar", ""));
            return true;
        }

        @Override
        public void enableNativePlugin(Object handle) {
        }

        @Override
        public void disableNativePlugin(Object handle) {
        }

        @Override
        public boolean isNativePluginLoaded(String id) {
            return nativeLoaded.contains(id);
        }

        @Override
        public boolean loadLibrary(File jarFile) {
            loadLibraryCalls.add(jarFile);
            return true;
        }
    }

    private static final class FakePlatform implements Platform {
        private final PlatformPluginHandler handler;
        private final MinecraftVersion version;

        FakePlatform(PlatformPluginHandler handler, MinecraftVersion version) {
            this.handler = handler;
            this.version = version;
        }

        @Override
        public com.xg7plugins.api.platform.PlatformType getPlatformType() {
            return com.xg7plugins.api.platform.PlatformType.PAPER_SPIGOT;
        }

        @Override
        public com.xg7plugins.api.platform.PlatformAdapter getPlatformAdapter() {
            throw new UnsupportedOperationException();
        }

        @Override
        public PlatformPluginHandler getPluginHandler() {
            return handler;
        }

        @Override
        public MinecraftVersion getMinecraftVersion() {
            return version;
        }

        @Override
        public com.xg7plugins.api.server.ServerInfo getServerInfo() {
            return null;
        }

        @Override
        public com.xg7plugins.api.server.ServerInfo getDefaultServerInfo() {
            return null;
        }

        @Override
        public void setServerInfo(com.xg7plugins.api.server.ServerInfo serverInfo) {
        }

        @Override
        public com.xg7plugins.api.server.ServerConnector getServerConnector() {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.xg7plugins.api.server.NetworkMessenger getNetworkMessenger() {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.xg7plugins.api.command.CommandRegistrar getCommandRegistrar() {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.xg7plugins.api.event.EventBus getEventBus() {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.xg7plugins.api.tasks.PlatformScheduler getScheduler() {
            return new com.xg7plugins.api.tasks.PlatformScheduler() {
                @Override
                public Platform platform() {
                    return FakePlatform.this;
                }

                @Override
                public void runSync(Plugin plugin, Runnable runnable) {
                    runnable.run();
                }

                @Override
                public com.xg7plugins.api.tasks.ScheduledTask scheduleSync(Plugin plugin, long delayTicks, Runnable runnable) {
                    return null;
                }

                @Override
                public com.xg7plugins.api.tasks.ScheduledTask scheduleSyncRepeating(Plugin plugin, long delayTicks, long periodTicks, java.util.function.Consumer<com.xg7plugins.api.tasks.ScheduledTask> task) {
                    return null;
                }

                @Override
                public void runAsync(Plugin plugin, Runnable runnable) {
                    runnable.run();
                }

                @Override
                public com.xg7plugins.api.tasks.ScheduledTask scheduleAsync(Plugin plugin, long delayTicks, Runnable runnable) {
                    return null;
                }

                @Override
                public com.xg7plugins.api.tasks.ScheduledTask scheduleAsyncRepeating(Plugin plugin, long delayTicks, long periodTicks, java.util.function.Consumer<com.xg7plugins.api.tasks.ScheduledTask> task) {
                    return null;
                }
            };
        }

        @Override
        public com.xg7plugins.api.text.TextProvider getTextProvider() {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.xg7plugins.api.actor.PlayerRegistry<?> getPlayerRegistry() {
            throw new UnsupportedOperationException();
        }

        @Override
        public CorePlugin getCore() {
            return CorePlugin.get();
        }

        @Override
        public void initialize(CorePlugin plugin) {
        }

        @Override
        public void enable() {
        }

        @Override
        public com.xg7plugins.api.actor.CommandActor getConsoleActor() {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.xg7plugins.api.actor.PlatformPlayer getPlayer(Object player) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.xg7plugins.api.actor.PlatformPlayer getPlayer(String name) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.xg7plugins.api.actor.OfflinePlatformPlayer getOfflinePlatformPlayer(Object player) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.xg7plugins.api.actor.OfflinePlatformPlayer getOfflinePlatformPlayer(String name) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.xg7plugins.api.actor.OfflinePlatformPlayer getOfflinePlatformPlayer(java.util.UUID id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void broadcastMessage(com.xg7plugins.api.text.Text text, boolean processActor) {
        }
    }

    private static final class TestPlugin implements Plugin {
        private final File folder;
        private boolean enabled;
        private final PluginLogger logger;

        TestPlugin(File folder) {
            this.folder = folder;
            this.logger = new PluginLogger(this, Logger.getLogger("DependencyManagerTest"));
        }

        @Override
        public String id() {
            return "DepTestPlugin";
        }

        @Override
        public PluginMetadata getMetadata() {
            return new MinimalMetadata();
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
        }

        @Override
        public PluginLogger getPluginLogger() {
            return logger;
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

    private static final class MinimalMetadata implements PluginMetadata {
        @Override
        public String name() {
            return "DepTestPlugin";
        }

        @Override
        public String defaultPrefix() {
            return "DepTest";
        }

        @Override
        public String description() {
            return "test";
        }

        @Override
        public int metricsId() {
            return 0;
        }

        @Override
        public String mainCommandName() {
            return "deptest";
        }

        @Override
        public List<String> mainCommandAliases() {
            return Collections.emptyList();
        }

        @Override
        public String[] asciiArt() {
            return new String[0];
        }

        @Override
        public Set<Collaborator> collaborators() {
            return Collections.emptySet();
        }

        @Override
        public Set<BetaTester> betaTesters() {
            return Collections.emptySet();
        }
    }
}
