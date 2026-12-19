package com.xg7plugins.modules.config.bind.defaultSections;

import com.xg7plugins.modules.config.bind.BindSection;
import com.xg7plugins.modules.database.ConnectionType;
import com.xg7plugins.modules.database.DatabaseConfig;

public class DatabaseSection implements BindSection {
    public boolean enabled = false;
    public String type = "H2";
    public String host = "localhost";
    public int port = 3306;
    public String database = "xg7plugins";
    public String username = "root";
    public String password = "";
    public String url = null;

    public DatabaseConfig toDatabaseConfig() {
        if (!enabled) {
            return DatabaseConfig.disabled();
        }

        return DatabaseConfig.builder()
                .enabled(enabled)
                .type(ConnectionType.valueOf(type))
                .host(host)
                .port(port)
                .database(database)
                .username(username)
                .password(password)
                .url(url)
                .build();

    }

}
