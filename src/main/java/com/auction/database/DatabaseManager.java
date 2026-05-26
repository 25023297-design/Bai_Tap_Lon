package com.auction.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Singleton quản lý kết nối MySQL — dùng HikariCP connection pool.
 * Cấu hình DB_URL, DB_USER, DB_PASS trước khi chạy.
 */
public class DatabaseManager {

    private static final String DB_URL  = "jdbc:mysql://kodama.proxy.rlwy.net:36827/railway?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "BbkplxsfdVgYaFnjuRIkNmjGVWUkQlXK";

    private static DatabaseManager instance;
    private final HikariDataSource dataSource;

    private DatabaseManager() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(DB_URL);
        config.setUsername(DB_USER);
        config.setPassword(DB_PASS);
        config.setMaximumPoolSize(10);          // tối đa 10 connection dùng chung
        config.setMinimumIdle(2);               // giữ sẵn 2 connection để response nhanh
        config.setConnectionTimeout(5000);      // chờ tối đa 5s để lấy connection
        config.setIdleTimeout(300000);          // đóng connection idle sau 5 phút
        config.setMaxLifetime(600000);          // tái tạo connection sau 10 phút
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");

        dataSource = new HikariDataSource(config);
        initSchema();
        System.out.println("✅ DatabaseManager khởi động thành công (HikariCP pool)!");
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) instance = new DatabaseManager();
        return instance;
    }

    /** Lấy connection từ pool (gọi xong nhớ close trong try-with-resources). */
    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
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
                image_data      MEDIUMBLOB,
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

        // Bảng auto_bids: lưu cấu hình autobid của từng bidder theo phiên
        // Client đọc từ đây để tự thực hiện autobid — không phụ thuộc RAM server
        String createAutoBids = """
            CREATE TABLE IF NOT EXISTS auto_bids (
                id          VARCHAR(36)  NOT NULL PRIMARY KEY,
                auction_id  VARCHAR(8)   NOT NULL,
                bidder_id   VARCHAR(8)   NOT NULL,
                max_bid     DOUBLE       NOT NULL,
                increment   DOUBLE       NOT NULL,
                is_active   TINYINT(1)   NOT NULL DEFAULT 1,
                created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                UNIQUE KEY uq_auction_bidder (auction_id, bidder_id),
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
            st.execute(createAutoBids);
            st.execute(seedAdmin);
            migrateImageColumn(conn);  // xử lý DB cũ còn dùng image_path
            System.out.println("✅ Schema MySQL sẵn sàng.");
        } catch (SQLException e) {
            throw new RuntimeException("❌ Không thể khởi tạo schema MySQL!", e);
        }
    }

    /**
     * Migration: nếu bảng items vẫn còn cột image_path (VARCHAR) từ phiên bản cũ,
     * thêm cột image_data (MEDIUMBLOB) rồi xoá cột cũ.
     * Chạy an toàn nhiều lần (kiểm tra trước khi ALTER).
     */
    private void migrateImageColumn(Connection conn) throws SQLException {
        // Kiểm tra xem cột image_path còn tồn tại không
        boolean hasOldCol = false;
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, "items", "image_path")) {
            hasOldCol = rs.next();
        }
        if (!hasOldCol) return; // đã migrate rồi, bỏ qua

        System.out.println("🔄 Đang migrate cột ảnh: image_path → image_data...");
        try (Statement st = conn.createStatement()) {
            // Thêm cột mới nếu chưa có
            try { st.execute("ALTER TABLE items ADD COLUMN image_data MEDIUMBLOB"); }
            catch (SQLException ignored) {} // cột đã tồn tại → bỏ qua
            // Xoá cột cũ
            st.execute("ALTER TABLE items DROP COLUMN image_path");
        }
        System.out.println("✅ Migration hoàn tất.");
    }
}