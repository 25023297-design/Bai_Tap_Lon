package com.auction.client;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

/**
 * ServerConfig – đọc/ghi IP server từ file config.
 *
 * File config: server.properties (cùng thư mục chạy app)
 * Nếu chưa có → dùng "localhost" (chế độ single machine).
 */
public class ServerConfig {

    private static final String CONFIG_FILE = "server.properties";
    private static final String KEY_HOST    = "server.host";
    private static final String KEY_PORT    = "server.port";

    private static String host = "localhost";
    private static int    port = 9999;

    static {
        load();
    }

    public static String getHost() { return host; }
    public static int    getPort() { return port; }

    /** Load config từ file. Nếu không có file → giữ default. */
    public static void load() {
        Path path = Paths.get(CONFIG_FILE);
        if (!Files.exists(path)) return;
        try (InputStream is = Files.newInputStream(path)) {
            Properties props = new Properties();
            props.load(is);
            String h = props.getProperty(KEY_HOST, "localhost").trim();
            String p = props.getProperty(KEY_PORT, "9999").trim();
            if (!h.isEmpty()) host = h;
            try { port = Integer.parseInt(p); } catch (NumberFormatException ignored) {}
            System.out.println("[Config] Server: " + host + ":" + port);
        } catch (IOException e) {
            System.err.println("[Config] Không đọc được " + CONFIG_FILE + ": " + e.getMessage());
        }
    }

    /** Lưu config mới vào file. */
    public static void save(String newHost, int newPort) {
        host = newHost.trim();
        port = newPort;
        Properties props = new Properties();
        props.setProperty(KEY_HOST, host);
        props.setProperty(KEY_PORT, String.valueOf(port));
        try (OutputStream os = Files.newOutputStream(Paths.get(CONFIG_FILE))) {
            props.store(os, "Auction System - Server Config");
            System.out.println("[Config] Đã lưu: " + host + ":" + port);
        } catch (IOException e) {
            System.err.println("[Config] Không lưu được config: " + e.getMessage());
        }
    }
}
