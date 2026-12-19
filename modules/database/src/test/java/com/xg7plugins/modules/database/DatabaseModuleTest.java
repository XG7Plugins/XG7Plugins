package com.xg7plugins.modules.database;

import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.PluginMetadata;
import com.xg7plugins.api.utils.PluginLogger;
import com.xg7plugins.api.utils.time.Time;
import com.xg7plugins.modules.database.repository.Repository;
import com.xg7plugins.modules.database.entity.Column;
import com.xg7plugins.modules.database.entity.Entity;
import com.xg7plugins.modules.database.entity.Pkey;
import com.xg7plugins.modules.database.entity.Table;
import com.xg7plugins.modules.database.query.Query;
import com.xg7plugins.modules.database.query.Transaction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseModuleTest {

    @TempDir
    Path dataFolder;

    private TestPlugin plugin;
    private DatabaseManager manager;

    @BeforeEach
    void setUp() {
        plugin = new TestPlugin(dataFolder.toFile());
        manager = new DatabaseManager();
        manager.setPoolConfig(DatabasePoolConfig.defaults());
        manager.connectPlugin(plugin, DatabaseConfig.builder().type(ConnectionType.SQLITE).build());
        manager.getTableCreator().createTableOf(plugin, User.class).join();
    }

    @AfterEach
    void tearDown() {
        manager.shutdown();
    }

    @Test
    void configDefaultsAndValidation() {
        DatabaseConfig sqlite = DatabaseConfig.sqlite();
        assertTrue(sqlite.isValid());
        assertEquals(ConnectionType.SQLITE, sqlite.getType());

        DatabaseConfig h2 = DatabaseConfig.h2();
        assertTrue(h2.isValid());
        assertEquals(ConnectionType.H2, h2.getType());

        assertFalse(DatabaseConfig.disabled().isValid());

        DatabaseConfig remote = DatabaseConfig.builder()
                .type(ConnectionType.MYSQL)
                .host("db.local")
                .port(3306)
                .database("users")
                .username("root")
                .password("secret")
                .build();
        assertTrue(remote.isValid());
        assertTrue(remote.checkCredentials());

        DatabaseConfig urlOnly = DatabaseConfig.builder()
                .type(ConnectionType.MARIADB)
                .host("")
                .url("jdbc:mariadb://localhost:3306/users")
                .build();
        assertTrue(urlOnly.isValid());
        assertFalse(urlOnly.checkCredentials());

        DatabasePoolConfig pool = DatabasePoolConfig.defaults();
        assertEquals(10, pool.getMaxPoolSize());
        assertEquals(5, pool.getMinIdle());
        assertEquals(Time.minutes(30), pool.getCacheExpires());
        assertFalse(pool.isAutoCommit());
    }

    @Test
    void queryResultCachesAndHandlesTypes() throws Exception {
        UUID id = UUID.randomUUID();
        User user = new User(id, "Alice", 30, Time.of(1_700_000_000_000L), true, Role.ADMIN, 9.5);

        manager.getProcessor().processTransaction(Transaction.insert(plugin, user));

        User loaded = Query.selectFrom(plugin, User.class, id).process(manager).get(User.class);
        assertNotNull(loaded);
        assertEquals(id, loaded.getID());
        assertEquals("Alice", loaded.getName());
        assertEquals(30, loaded.getAge());
        assertEquals(Time.of(1_700_000_000_000L), loaded.getCreatedAt());
        assertTrue(loaded.isActive());
        assertEquals(Role.ADMIN, loaded.getRole());
        assertEquals(9.5, loaded.getScore());

        assertTrue(manager.containsCachedEntity(plugin, id.toString()).join());
        User cached = manager.<User>getCachedEntity(plugin, id.toString()).join();
        assertEquals(id, cached.getID());

        List<User> all = Query.selectAllFrom(plugin, User.class).process(manager).getList(User.class);
        assertEquals(1, all.size());
        assertEquals("Alice", all.get(0).getName());
    }

    @Test
    void h2CrudWorks() throws Exception {
        TestPlugin h2Plugin = new TestPlugin(dataFolder.resolve("h2").toFile());
        DatabaseManager h2Manager = new DatabaseManager();
        h2Manager.setPoolConfig(DatabasePoolConfig.defaults());
        h2Manager.connectPlugin(h2Plugin, DatabaseConfig.h2());

        try {
            h2Manager.getTableCreator().createTableOf(h2Plugin, User.class).join();

            UUID id = UUID.randomUUID();
            User user = new User(id, "H2 User", 42, Time.of(1_650_000_000_000L), true, Role.USER, 7.75);

            h2Manager.getProcessor().processTransaction(Transaction.insert(h2Plugin, user));

            User loaded = Query.selectFrom(h2Plugin, User.class, id).process(h2Manager).get(User.class);
            assertNotNull(loaded);
            assertEquals(id, loaded.getID());
            assertEquals("H2 User", loaded.getName());
            assertEquals(42, loaded.getAge());
            assertEquals(Time.of(1_650_000_000_000L), loaded.getCreatedAt());
            assertTrue(loaded.isActive());
            assertEquals(Role.USER, loaded.getRole());
            assertEquals(7.75, loaded.getScore());

            loaded.setName("H2 Updated");
            loaded.setAge(43);
            loaded.setRole(Role.ADMIN);
            h2Manager.getProcessor().processTransaction(Transaction.update(h2Plugin, loaded));

            User updated = Query.selectFrom(h2Plugin, User.class, id).process(h2Manager).get(User.class);
            assertNotNull(updated);
            assertEquals("H2 Updated", updated.getName());
            assertEquals(43, updated.getAge());
            assertEquals(Role.ADMIN, updated.getRole());

            assertEquals(1, Query.selectAllFrom(h2Plugin, User.class).process(h2Manager).getList(User.class).size());

            h2Manager.getProcessor().processTransaction(Transaction.delete(h2Plugin, updated));
            assertNull(Query.selectFrom(h2Plugin, User.class, id).process(h2Manager).get(User.class));
            assertFalse(h2Manager.getProcessor().exists(h2Plugin, User.class, id));
        } finally {
            h2Manager.shutdown();
        }
    }

    @Test
    void repositoryInsertUpdateDelete() throws Exception {
        TestRepository repository = new TestRepository(plugin, manager);
        UUID id = UUID.randomUUID();

        User user = new User(id, "Bob", 20, Time.of(1_600_000_000_000L), false, Role.USER, 5.25);
        assertTrue(repository.add(user));
        assertNotNull(repository.get(id));

        manager.unCacheEntity(plugin, id.toString());
        User loaded = repository.get(id);
        assertNotNull(loaded);
        assertEquals("Bob", loaded.getName());
        assertEquals(Role.USER, loaded.getRole());

        loaded.setName("Robert");
        loaded.setAge(21);
        loaded.setRole(Role.ADMIN);
        assertTrue(repository.update(loaded));

        manager.unCacheEntity(plugin, id.toString());
        User updated = repository.get(id);
        assertNotNull(updated);
        assertEquals("Robert", updated.getName());
        assertEquals(21, updated.getAge());
        assertEquals(Role.ADMIN, updated.getRole());

        assertEquals(1, repository.getAll().size());
        assertEquals(1, repository.getAllAsync().join().size());

        assertTrue(repository.delete(updated));
        assertNull(repository.get(id));
        assertFalse(manager.getProcessor().exists(plugin, User.class, id));
    }

    @Table(name = "test_users")
    public static class User implements Entity<UUID> {

        @Pkey
        @Column(name = "id")
        private UUID id;

        @Column(name = "name")
        private String name;

        @Column(name = "age")
        private int age;

        @Column(name = "created_at")
        private Time createdAt;

        @Column(name = "active")
        private boolean active;

        @Column(name = "role")
        private Role role;

        @Column(name = "score")
        private double score;

        public User() {
        }

        public User(UUID id, String name, int age, Time createdAt, boolean active, Role role, double score) {
            this.id = id;
            this.name = name;
            this.age = age;
            this.createdAt = createdAt;
            this.active = active;
            this.role = role;
            this.score = score;
        }

        @Override
        public UUID getID() {
            return id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getAge() {
            return age;
        }

        public void setAge(int age) {
            this.age = age;
        }

        public Time getCreatedAt() {
            return createdAt;
        }

        public boolean isActive() {
            return active;
        }

        public Role getRole() {
            return role;
        }

        public void setRole(Role role) {
            this.role = role;
        }

        public double getScore() {
            return score;
        }
    }

    public enum Role {
        USER,
        ADMIN
    }

    private static final class TestRepository implements Repository<UUID, User> {

        private final Plugin plugin;
        private final DatabaseManager manager;

        private TestRepository(Plugin plugin, DatabaseManager manager) {
            this.plugin = plugin;
            this.manager = manager;
        }

        @Override
        public DatabaseManager getDatabaseManager() {
            return manager;
        }

        @Override
        public Plugin getPlugin() {
            return plugin;
        }

        @Override
        public Class<User> getEntityClass() {
            return User.class;
        }
    }

    private static final class TestPlugin implements Plugin {

        private final File folder;
        private final PluginLogger logger;
        private boolean enabled;

        private TestPlugin(File folder) {
            this.folder = folder;
            this.logger = new PluginLogger(this, Logger.getLogger("database-test-" + System.nanoTime()));
            this.logger.setLoggingEnabled(false);
        }

        @Override
        public String id() {
            return "TestPlugin";
        }

        @Override
        public String getPrefix() {
            return "Test";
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
}
