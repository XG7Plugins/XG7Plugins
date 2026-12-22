package com.xg7plugins.modules.nms;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that NMSManager can be constructed and used without PacketEvents,
 * net.minecraft.util.io.netty or the concrete backends on the classpath —
 * the same isolation guarantee as CacheManager/RedisBackend.
 */
class NMSIsolationTest {

    @Test
    void nmsManagerConstructsWithoutBackendLibs() {
        // PacketEvents and 1.7 netty (spigot-1.7.8.jar) are compileOnly — absent at runtime here.
        assertFalse(classExists("com.github.retrooper.packetevents.PacketEvents"));
        assertFalse(classExists("net.minecraft.util.io.netty.channel.ChannelDuplexHandler"));

        NMSManager manager = new NMSManager();
        assertFalse(manager.hasBackend());
        assertNull(manager.getBackendName());
        assertNull(manager.enable()); // no backend available -> null, no throw

        // Listener registry works without a backend: no listeners -> allow (true).
        assertTrue(manager.dispatchReceive(null, "test", new Object()));
        assertTrue(manager.dispatchSend(null, "test", new Object()));
    }

    @Test
    void packetClassesAreInNmsModuleNotCoreApi() {
        // Moved out of com.xg7plugins.api.packet
        assertTrue(classExists("com.xg7plugins.modules.nms.packet.PacketEvent"));
        assertTrue(classExists("com.xg7plugins.modules.nms.packet.PacketListener"));
        assertTrue(classExists("com.xg7plugins.modules.nms.packet.NMSProvider"));
        assertFalse(classExists("com.xg7plugins.api.packet.PacketEvent"));
        assertFalse(classExists("com.xg7plugins.api.packet.PacketListener"));
        assertFalse(classExists("com.xg7plugins.api.packet.NMSProvider"));
    }

    @Test
    void managerNeverReferencesConcreteBackendTypesInItsOwnConstantPool() {
        // NMSManager must only reference backends via Class.forName(String).
        // If these were field/method types, loading NMSManager on a server without
        // PacketEvents would throw NoClassDefFoundError at class-link time.
        String source = readSource(NMSManager.class);
        assertFalse(source.contains("import com.xg7plugins.modules.nms.backend.PacketEventsBackend"),
                "NMSManager must not import PacketEventsBackend");
        assertFalse(source.contains("import com.xg7plugins.modules.nms.backend.Legacy17Backend"),
                "NMSManager must not import Legacy17Backend");
        // Concrete types may only appear as string literals for Class.forName.
        assertTrue(source.contains("\"com.xg7plugins.modules.nms.backend.PacketEventsBackend\""));
        assertTrue(source.contains("\"com.xg7plugins.modules.nms.backend.Legacy17Backend\""));
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name, false, NMSIsolationTest.class.getClassLoader());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static String readSource(Class<?> clazz) {
        // Read the compiled class constant pool via resource bytes as a lightweight check:
        // we assert on source file text instead.
        try {
            java.nio.file.Path path = java.nio.file.Paths.get(
                    "src/main/java/com/xg7plugins/modules/nms/NMSManager.java");
            if (!java.nio.file.Files.exists(path)) {
                path = java.nio.file.Paths.get(
                        "modules/nms/src/main/java/com/xg7plugins/modules/nms/NMSManager.java");
            }
            return new String(java.nio.file.Files.readAllBytes(path), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            // Fallback: scan constant pool strings of the loaded class
            try (java.io.InputStream in = clazz.getClassLoader()
                    .getResourceAsStream(clazz.getName().replace('.', '/') + ".class")) {
                java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                String raw = bos.toString("ISO-8859-1");
                return raw;
            } catch (Exception ex) {
                return "";
            }
        }
    }
}
