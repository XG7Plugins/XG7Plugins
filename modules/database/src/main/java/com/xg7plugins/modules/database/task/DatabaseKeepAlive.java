package com.xg7plugins.modules.database.task;

import com.xg7plugins.api.tasks.Scheduled;
import com.xg7plugins.modules.database.DatabaseManager;
import com.xg7plugins.modules.database.DatabaseModule;

public class DatabaseKeepAlive {

    public static final String ID = "keep-alive-database";

    private final DatabaseManager databaseManager;

    public DatabaseKeepAlive(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    @Scheduled(id = ID, period = "10m", executor = DatabaseModule.ID, isNative = false, autoStart = false)
    public void run() {
        databaseManager.keepAliveSQLiteConnections();
    }
}
