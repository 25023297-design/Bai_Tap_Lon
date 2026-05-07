module com.auction.auctionsystem {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.base;

    opens com.auction.auctionsystem to javafx.fxml;
    opens com.auction to javafx.fxml;

    exports com.auction.auctionsystem;
    exports com.auction;
    exports com.auction.model;
    exports com.auction.model.item;
    exports com.auction.model.user;
    exports com.auction.pattern;
}