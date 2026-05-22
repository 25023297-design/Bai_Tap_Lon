package com.auction.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Singleton quản lý kết nối MySQL.
 * Cấu hình DB_URL, DB_USER, DB_PASS trước khi chạy.
 */
public class DatabaseManager {

    private static final String DB_URL  = "jdbc:mysql://kodama.proxy.rlwy.net:36827/railway?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "BbkplxsfdVgYaFnjuRIkNmjGVWUkQlXK";

    private static DatabaseManager instance;

    private DatabaseManager() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            initSchema();
            System.out.println("✅ DatabaseManager khởi động thành công!");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("❌ Không tìm thấy MySQL JDBC Driver! Kiểm tra pom.xml.", e);
        }
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) instance = new DatabaseManager();
        return instance;
    }

    /** Lấy 1 connection mới từ DriverManager (gọi xong nhớ close trong try-with-resources). */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // DDL – tự tạo bảng nếu chưa có
    // ─────────────────────────────────────────────────────────────────────────
    private void initSchema() {
        String createUsers = """
            CREATE TABLE IF NOT EXISTS users (
                id           VARCHAR(8)   NOT NULL PRIMARY KEY,
                username     VARCHAR(100) NOT NULL,
                password     VARCHAR(255) NOT NULL,
                email        VARCHAR(150) NOT NULL UNIQUE,
                full_name    VARCHAR(150) NOT NULL,
                role         ENUM('ADMIN','SELLER','BIDDER') NOT NULL DEFAULT 'BIDDER',
                is_active    TINYINT(1)   NOT NULL DEFAULT 1,
                balance      DOUBLE       NOT NULL DEFAULT 0,
                total_revenue DOUBLE      NOT NULL DEFAULT 0,
                total_items  INT          NOT NULL DEFAULT 0
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
        """;

        String createItems = """
            CREATE TABLE IF NOT EXISTS items (
                id              VARCHAR(8)   NOT NULL PRIMARY KEY,
                name            VARCHAR(200) NOT NULL,
                description     TEXT,
                starting_price  DOUBLE       NOT NULL,
                current_price   DOUBLE       NOT NULL,
                seller_id       VARCHAR(8)   NOT NULL,
                status          ENUM('PENDING','ACTIVE','SOLD','UNSOLD','REMOVED') NOT NULL DEFAULT 'PENDING',
                category        ENUM('ART','ELECTRONICS','VEHICLE') NOT NULL,
                image_path      VARCHAR(500),
                -- Art
                artist          VARCHAR(150),
                year_created    INT,
                medium          VARCHAR(100),
                certified       TINYINT(1),
                -- Electronics
                brand           VARCHAR(100),
                warranty_months INT,
                condition_type  ENUM('NEW','LIKE_NEW','USED'),
                -- Vehicle
                vehicle_type    ENUM('CAR','MOTORCYCLE','TRUCK'),
                vehicle_brand   VARCHAR(100),
                vehicle_year    INT,
                mileage         INT,
                FOREIGN KEY (seller_id) REFERENCES users(id) ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
        """;

        String createAuctions = """
            CREATE TABLE IF NOT EXISTS auctions (
                id               VARCHAR(8)   NOT NULL PRIMARY KEY,
                item_id          VARCHAR(8)   NOT NULL,
                seller_id        VARCHAR(8)   NOT NULL,
                current_price    DOUBLE       NOT NULL,
                current_leader_id VARCHAR(8),
                start_time       DATETIME     NOT NULL,
                end_time         DATETIME     NOT NULL,
                status           ENUM('OPEN','RUNNING','FINISHED','PAID','CANCELLED') NOT NULL DEFAULT 'OPEN',
                FOREIGN KEY (item_id)    REFERENCES items(id)  ON DELETE CASCADE,
                FOREIGN KEY (seller_id)  REFERENCES users(id)  ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
        """;

        String createBids = """
            CREATE TABLE IF NOT EXISTS bid_transactions (
                id          VARCHAR(36)  NOT NULL PRIMARY KEY,
                auction_id  VARCHAR(8)   NOT NULL,
                bidder_id   VARCHAR(8)   NOT NULL,
                amount      DOUBLE       NOT NULL,
                status      ENUM('ACTIVE','OUTBID','WON','CANCELLED') NOT NULL DEFAULT 'ACTIVE',
                bid_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (auction_id) REFERENCES auctions(id) ON DELETE CASCADE,
                FOREIGN KEY (bidder_id)  REFERENCES users(id)    ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
        """;

        // Seed tài khoản admin mặc định
        String seedAdmin = """
            INSERT IGNORE INTO users (id, username, password, email, full_name, role, is_active, balance)
            VALUES ('admin001', 'admin', 'admin123', 'admin@demo.com', 'Admin Demo', 'ADMIN', 1, 0);
        """;

        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            st.execute(createUsers);
            st.execute(createItems);
            st.execute(createAuctions);
            st.execute(createBids);
            st.execute(seedAdmin);
            System.out.println("✅ Schema MySQL sẵn sàng.");
        } catch (SQLException e) {
            throw new RuntimeException("❌ Không thể khởi tạo schema MySQL!", e);
        }
    }
}
