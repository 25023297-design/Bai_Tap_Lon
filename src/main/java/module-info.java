module com.auction.auctionsystem {
    // Java modules
    requires java.base;
    requires java.sql;          // ✅ MySQL JDBC

    // JavaFX modules
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;

    // Open packages for JavaFX FXML reflection
    opens com.auction.auctionsystem to javafx.fxml;
    opens com.auction to javafx.fxml;
    opens com.auction.model to javafx.fxml;
    opens com.auction.model.item to javafx.fxml;
    opens com.auction.model.user to javafx.fxml;

    // Export packages
    exports com.auction.auctionsystem;
    exports com.auction;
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
