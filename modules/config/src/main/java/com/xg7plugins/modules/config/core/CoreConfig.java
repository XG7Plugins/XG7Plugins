package com.xg7plugins.modules.config.core;

import com.xg7plugins.api.utils.time.Time;
import com.xg7plugins.modules.config.bind.ConfigBind;
import com.xg7plugins.modules.config.bind.RequiresRestart;

import java.util.HashMap;
import java.util.Map;

@ConfigBind(file = "core/core")
public class CoreConfig {

    @RequiresRestart
    public static int SCHEDULED_TASKS_THREADS = 8;

    @RequiresRestart
    public static Time HTTP_REQUESTS_TIMEOUT = Time.seconds(10);

    @RequiresRestart
    public static boolean DISABLE_VERSION_CHECK = false;

    public static Map<String, String> GLOBAL_VARIABLES = new HashMap<>();

    public static class Server {
        public static String SERVER_NAME = null;
        public static String IP = null;
        public static Integer PORT = null;
    }

    public static class TimePlaceholders {
        public static String MILLISECONDS = "ms";
        public static String SECONDS = "s";
        public static String MINUTES = "m";
        public static String HOURS = "h";
        public static String DAYS = "d";
    }

    public static class DatabasePoolConfiguration {

        public static Time CACHE_EXPIRES = Time.minutes(30);
        public static Time CONNECTION_TIMEOUT = Time.seconds(10);
        public static Time IDLE_TIMEOUT = Time.minutes(10);

        public static int MAX_POOL_SIZE = 10;
        public static int MIN_IDLE_CONNECTIONS = 5;

        public static Time KEEP_ALIVE_TASK_DELAY = Time.minutes(10);

    }

    public static class RedisPoolConfiguration {

        public static boolean CACHE_EXPIRES = true;

        public static int MAX_POOL_SIZE = 10;
        public static int MIN_IDLE_CONNECTIONS = 10;
        public static int MAX_IDLE_CONNECTIONS = 50;
        public static int MAX_CONNECTIONS = 100;

        public static Time MAX_WAIT_TIME = Time.seconds(10);

    }

}
