package com.xg7plugins.modules.database;

import com.xg7plugins.api.dependency.LibraryDependency;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import lombok.Getter;

@Getter
public enum ConnectionType {

    SQLITE(
            "sqlite-jdbc",
            "org.sqlite.JDBC",
            "jdbc:sqlite:",
            "https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.46.1.3/sqlite-jdbc-3.46.1.3.jar"
    ),
    H2(
            "h2",
            "org.h2.Driver",
            "jdbc:h2:file:",
            "https://repo1.maven.org/maven2/com/h2database/h2/2.2.224/h2-2.2.224.jar"
    ),
    MYSQL(
            "mysql-connector-j",
            "com.mysql.cj.jdbc.Driver",
            "jdbc:mysql://",
            "https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar"
    ),
    MARIADB(
            "mariadb-java-client",
            "org.mariadb.jdbc.Driver",
            "jdbc:mariadb://",
            "https://repo1.maven.org/maven2/org/mariadb/jdbc/mariadb-java-client/3.4.1/mariadb-java-client-3.4.1.jar"
    );

    private final String dependencyId;
    private final String driverClassName;
    private final String urlPrefix;
    private final String downloadUrl;

    ConnectionType(String dependencyId, String driverClassName, String urlPrefix, String downloadUrl) {
        this.dependencyId = dependencyId;
        this.driverClassName = driverClassName;
        this.urlPrefix = urlPrefix;
        this.downloadUrl = downloadUrl;
    }

    public LibraryDependency toDependency() {
        return LibraryDependency.ofClass(dependencyId, downloadUrl, driverClassName, true);
    }

    public boolean isDriverLoaded() {
        return ReflectionClass.exists(driverClassName);
    }
}