package com.xg7plugins.modules.database.connector;

import com.xg7plugins.modules.database.ConnectionType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectorRegistry {

    private final Map<ConnectionType, Connector> connectors = new ConcurrentHashMap<>();

    public void registerConnector(Connector connector) {
        connectors.put(connector.getType(), connector);
    }

    public Connector getConnector(ConnectionType type) {
        return type == null ? null : connectors.get(type);
    }
}
