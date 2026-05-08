module com.auction.auctionsystem {
    // Java modules
    requires java.base;

    // JavaFX modules
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;

    // Third-party libraries
    requires com.google.gson;  // Thêm Gson support

    // Open packages for JavaFX FXML reflection
    opens com.auction.auctionsystem to javafx.fxml;
    opens com.auction to javafx.fxml;
    opens com.auction.model to javafx.fxml;
    opens com.auction.model.item to javafx.fxml;
    opens com.auction.model.user to javafx.fxml;
    opens com.auction.storage to com.google.gson;  // Cho Gson truy cập reflection

    // Export packages
    exports com.auction.auctionsystem;
    exports com.auction;
    exports com.auction.model;
    exports com.auction.model.item;
    exports com.auction.model.user;
    exports com.auction.pattern;
    exports com.auction.storage;  // Export storage package
}