package com.xg7plugins.modules.database;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class DatabaseConfig {

    @Builder.Default
    boolean enabled = true;

    @Builder.Default
    ConnectionType type = ConnectionType.SQLITE;

    @Builder.Default
    String host = "localhost";

    @Builder.Default
    int port = 3306;

    @Builder.Default
    String database = "xg7plugins";

    @Builder.Default
    String username = "root";

    @Builder.Default
    String password = "";

    @Builder.Default
    String url = "";

    public static DatabaseConfig sqlite() {
        return DatabaseConfig.builder().type(ConnectionType.SQLITE).build();
    }

    public static DatabaseConfig h2() {
        return DatabaseConfig.builder().type(ConnectionType.H2).build();
    }

    public static DatabaseConfig disabled() {
        return DatabaseConfig.builder().enabled(false).build();
    }

    public boolean hasURL() {
        return url != null && !url.trim().isEmpty();
    }

    public boolean checkCredentials() {
        return !(host == null || host.trim().isEmpty() || port <= 0 || database == null || database.trim().isEmpty());
    }

    public boolean isValid() {
        if (!enabled) return false;
        if (type == null) return false;
        if (type == ConnectionType.SQLITE || type == ConnectionType.H2) return true;
        return hasURL() || checkCredentials();
    }
}
