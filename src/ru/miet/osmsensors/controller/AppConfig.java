package ru.miet.osmsensors.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class AppConfig {
    private static final String DEFAULT_DB_FILE = "sensors.csv";

    private final boolean debug;
    private final boolean autotests;
    private final String dbfile;

    private AppConfig(boolean debug, boolean autotests, String dbfile) {
        this.debug = debug;
        this.autotests = autotests;
        this.dbfile = dbfile;
    }

    public static AppConfig load(Path file) throws IOException {
        if (!Files.exists(file)) {
            throw new IOException("Файл настроек не найден: " + file.toAbsolutePath());
        }

        Properties props = new Properties();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            props.load(reader);
        }

        boolean debug = Boolean.parseBoolean(props.getProperty("debug", "false").trim());
        boolean autotests = Boolean.parseBoolean(props.getProperty("autotests", "false").trim());
        String dbfile = props.getProperty("dbfile", DEFAULT_DB_FILE).trim();

        return new AppConfig(debug, autotests, dbfile);
    }

    public boolean isDebug() {
        return debug;
    }

    public boolean isAutotests() {
        return autotests;
    }

    public String getDbfile() {
        return dbfile;
    }
}