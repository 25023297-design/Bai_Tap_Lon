module com.auction.auctionsystem {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.base;
    requires com.google.gson;

    opens com.auction.auctionsystem to javafx.fxml;
    opens com.auction to javafx.fxml;
    opens com.auction.model to com.google.gson;

    exports com.auction.auctionsystem;
    exports com.auction;
    exports com.auction.model;
    exports com.auction.model.item;
    exports com.auction.model.user;
    exports com.auction.pattern;
}