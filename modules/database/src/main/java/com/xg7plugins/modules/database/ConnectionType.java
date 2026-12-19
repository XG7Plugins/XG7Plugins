package com.xg7plugins.modules.database;

import lombok.Getter;

@Getter
public enum ConnectionType {

    SQLITE("org.sqlite.JDBC", "jdbc:sqlite:"),
    H2("org.h2.Driver", "jdbc:h2:file:"),
    MYSQL("com.mysql.cj.jdbc.Driver", "jdbc:mysql://"),
    MARIADB("org.mariadb.jdbc.Driver", "jdbc:mariadb://");

    private final String driverClassName;
    private final String urlPrefix;

    ConnectionType(String driverClassName, String urlPrefix) {
        this.driverClassName = driverClassName;
        this.urlPrefix = urlPrefix;
    }

    public boolean isDriverLoaded() {
        try {
            Class.forName(driverClassName);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
