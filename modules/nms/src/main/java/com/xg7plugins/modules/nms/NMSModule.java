package com.xg7plugins.modules.nms;

import com.xg7plugins.api.dependency.LibraryDependency;
import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.module.ModuleNotFoundException;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.ReloadCause;
import lombok.Getter;

import java.util.Collections;
import java.util.List;

/**
 * NMS/packet module: raw packets, packet listeners and basic player UI helpers.
 * Lifecycle only; logic lives in {@link NMSManager}.
 * <p>
 * Registered as a soft/optional module so servers without a compatible backend
 * (or without PacketEvents on 1.8+) still boot cleanly.
 */
@Getter
public class NMSModule implements Module {

    public static final String ID = "nms";

    private final NMSManager manager = new NMSManager();

    @Override
    public String getId() {
        return ID;
    }

    public static NMSModule get() {
        return CorePlugin.get().getModule(NMSModule.class)
                .orElseThrow(() -> new ModuleNotFoundException(ID));
    }

    public static NMSManager manager() {
        return get().getManager();
    }

    /**
     * Optional: download/inject PacketEvents API when the class is not already
     * present (e.g. plugin not installed). {@code required=false} so missing
     * PacketEvents never fails the module — NMSManager falls back or no-ops.
     */
    @Override
    public List<LibraryDependency> getLibraryDependencies() {
        return Collections.singletonList(LibraryDependency.ofClass(
                "packetevents-api",
                "https://repo.codemc.io/repository/maven-releases/com/github/retrooper/packetevents-api/2.14.0/packetevents-api-2.14.0.jar",
                "com.github.retrooper.packetevents.PacketEvents",
                false
        ));
    }

    @Override
    public void onLoad(CorePlugin core) {
        core.getPluginLogger().info("load", "NMS module loaded.");
    }

    @Override
    public void onEnable(CorePlugin core) {
        ReloadCause.registerGlobalCause(new ReloadCause(ID));
        String backend = manager.enable();
        if (backend != null) core.getPluginLogger().info("load", "NMS module enabled (backend: " + backend + ").");
        else core.getPluginLogger().warn("load", "NMS module enabled without a backend; packet features are disabled.");

    }

    @Override
    public void onDisable(CorePlugin core) {
        manager.disable();
        core.getPluginLogger().info("info", "NMS module disabled.");
    }

    @Override
    public void onReload(CorePlugin core, ReloadCause cause) {
        if (cause != null && !cause.equals(ID) && !cause.equals(ReloadCause.MODULES)) return;
        manager.reload();
        core.getPluginLogger().info("info", "NMS module reloaded.");

    }

    @Override
    public List<ReloadCause> reloadCauses() {
        return Collections.singletonList(new ReloadCause(ID));
    }
}
