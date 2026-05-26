module com.auction.auctionsystem {
    // Java modules
    requires java.base;
    requires java.sql;          // ✅ MySQL JDBC
    requires java.desktop;      // ✅ BufferedImage, ImageIO (xử lý ảnh)

    // JavaFX modules
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;

    // ✅ HikariCP connection pool
    requires com.zaxxer.hikari;

    // Open packages for JavaFX FXML reflection
    opens com.auction.auctionsystem to javafx.fxml;
    opens com.auction.model to javafx.fxml;
    opens com.auction.model.item to javafx.fxml;
    opens com.auction.model.user to javafx.fxml;

    // Export packages
    exports com.auction.auctionsystem;
    exports com.auction.model;
    exports com.auction.model.item;
    exports com.auction.model.user;
    exports com.auction.pattern;
    exports com.auction.dao;
    exports com.auction.database;

    // ✅ Export package mới: Server + Client
    exports com.auction.server;
    exports com.auction.client;
}