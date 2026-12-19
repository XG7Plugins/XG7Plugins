package com.xg7plugins.api.server;

import com.xg7plugins.api.platform.PlatformType;
import lombok.*;

@Value
public class ServerInfo {

    String name;
    String address;
    int port;
    PlatformType platformType;

}
