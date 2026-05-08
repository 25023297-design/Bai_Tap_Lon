package com.auction.auctionsystem;

import com.auction.AuctionDetailController;
import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.pattern.AuctionManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AuctionListController {

    @FXML private FlowPane auctionGrid;
    @FXML private TextField searchField;

    private Bidder currentBidder;

    private static final java.util.Map<String, String> CATEGORY_ICONS = java.util.Map.of(
            "Electronics", "💻",
            "Art",         "🖼️",
            "Vehicle",     "🚗"
    );

    @FXML
    public void initialize() {
        loadAuctionCards(null, null);
        searchField.textProperty().addListener((obs, o, n) -> loadAuctionCards(n, null));
    }

    public void setBidder(Bidder bidder) {
        this.currentBidder = bidder;
    }

    @FXML
    private void handleLogout() {
        navigate("/auctionsystem/login-view.fxml", 900, 600);
    }

    @FXML
    private void goToDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/auctionsystem/bidder-dashboard-view.fxml"));
            Scene scene = new Scene(loader.load(), 1200, 750);
            BidderDashboardController ctrl = loader.getController();
            if (currentBidder != null) ctrl.setBidder(currentBidder);
            Stage stage = (Stage) searchField.getScene().getWindow();
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML private void filterAll()      { loadAuctionCards(searchField.getText(), null); }
    @FXML private void filterRunning()  { loadAuctionCards(searchField.getText(), Auction.AuctionStatus.RUNNING); }
    @FXML private void filterUpcoming() { loadAuctionCards(searchField.getText(), Auction.AuctionStatus.OPEN); }
    @FXML private void filterFinished() { loadAuctionCards(searchField.getText(), Auction.AuctionStatus.FINISHED); }

    private void loadAuctionCards(String keyword, Auction.AuctionStatus filterStatus) {
        auctionGrid.getChildren().clear();

        List<Auction> auctions = AuctionManager.getInstance().getAuctions();
        List<Item>    items    = AuctionManager.getInstance().getItems();
        String kw = (keyword == null) ? "" : keyword.toLowerCase().trim();

        List<VBox> cards = new ArrayList<>();
        for (Auction auction : auctions) {
            Item item = items.stream()
                    .filter(i -> i.getId().equals(auction.getItemId()))
                    .findFirst().orElse(null);

            if (filterStatus != null && auction.getStatus() != filterStatus) continue;

            String itemName = (item != null) ? item.getName() : "Sản phẩm #" + auction.getItemId();
            String category = (item != null) ? item.getClass().getSimpleName() : "Khác";
            if (!kw.isEmpty()
                    && !itemName.toLowerCase().contains(kw)
                    && !category.toLowerCase().contains(kw)) continue;

            cards.add(createCard(auction, item));
        }

        if (cards.isEmpty()) {
            Label noResult = new Label(auctions.isEmpty()
                    ? "Chưa có phiên đấu giá nào.\nSeller hãy đăng sản phẩm!"
                    : "Không tìm thấy sản phẩm nào!");
            noResult.setWrapText(true);
            noResult.setStyle("-fx-font-size: 15; -fx-text-fill: #888;" +
                    "-fx-padding: 60; -fx-text-alignment: center;");
            auctionGrid.getChildren().add(noResult);
        } else {
            auctionGrid.getChildren().addAll(cards);
        }
    }

    private VBox createCard(Auction auction, Item item) {
        String category    = (item != null) ? item.getClass().getSimpleName() : "Khác";
        String icon        = CATEGORY_ICONS.getOrDefault(category, "📦");
        String name        = (item != null) ? item.getName() : "Sản phẩm #" + auction.getItemId();
        String price       = String.format("%,.0f đ", auction.getCurrentHighestBid());
        String description = (item != null) ? item.getDescription() : "";

        String timerText; String statusKey;
        switch (auction.getStatus()) {
            case RUNNING -> {
                long secs = Duration.between(LocalDateTime.now(), auction.getEndTime()).getSeconds();
                timerText = secs > 0 ? String.format("%02d:%02d:%02d",
                        secs/3600, (secs%3600)/60, secs%60) : "Hết giờ";
                statusKey = "RUNNING";
            }
            case OPEN     -> { timerText = "Sắp bắt đầu"; statusKey = "UPCOMING"; }
            case FINISHED, PAID -> { timerText = "Đã kết thúc"; statusKey = "FINISHED"; }
            default       -> { timerText = auction.getStatus().toString(); statusKey = "FINISHED"; }
        }

        VBox card = new VBox(10);
        card.setPrefWidth(220); card.setPadding(new Insets(20)); card.setAlignment(Pos.CENTER);
        card.setStyle("-fx-background-color: #12122a; -fx-background-radius: 14;" +
                "-fx-border-color: #2a2a4a; -fx-border-radius: 14; -fx-border-width: 1;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 12, 0, 0, 4);");

        Label iconLbl = new Label(icon); iconLbl.setStyle("-fx-font-size: 40;");
        Label nameLbl = new Label(name);
        nameLbl.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: white;");
        nameLbl.setWrapText(true);
        Label priceLbl = new Label(price);
        priceLbl.setStyle("-fx-font-size: 13; -fx-text-fill: #f0a500; -fx-font-weight: bold;");
        Label timerLbl = new Label("⏱ " + timerText);
        timerLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #555;");

        Label badge = new Label();
        switch (statusKey) {
            case "RUNNING"  -> { badge.setText("🟢 Đang diễn ra");
                badge.setStyle("-fx-background-color: rgba(74,222,128,0.15); -fx-text-fill: #4ade80;" +
                        "-fx-padding: 3 10; -fx-background-radius: 10; -fx-font-size: 11;"); }
            case "UPCOMING" -> { badge.setText("🔵 Sắp bắt đầu");
                badge.setStyle("-fx-background-color: rgba(96,165,250,0.15); -fx-text-fill: #60a5fa;" +
                        "-fx-padding: 3 10; -fx-background-radius: 10; -fx-font-size: 11;"); }
            default -> { badge.setText("⚫ Đã kết thúc");
                badge.setStyle("-fx-background-color: #1e1e1e; -fx-text-fill: #666;" +
                        "-fx-padding: 3 10; -fx-background-radius: 10; -fx-font-size: 11;"); }
        }

        Button detailBtn = new Button("Xem chi tiết →");
        detailBtn.setPrefWidth(180);
        detailBtn.setStyle("-fx-background-color: linear-gradient(to right, #f0a500, #e67e00);" +
                "-fx-text-fill: white; -fx-background-radius: 8;" +
                "-fx-padding: 8; -fx-cursor: hand; -fx-font-size: 12;");

        final String[] cardData = { icon, name, price, timerText, statusKey,
                category, "Seller #" + auction.getSellerId(), description };

        final Auction finalAuction = auction;
        detailBtn.setOnAction(event -> {
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/auction-detail-view.fxml"));
                Scene scene = new Scene(loader.load(), 1200, 750);
                AuctionDetailController ctrl = loader.getController();
                ctrl.setData(cardData);
                // ← truyền bidder và auction để detail giữ được context
                if (currentBidder != null) ctrl.setBidder(currentBidder);
                ctrl.setAuction(finalAuction);
                Stage stage = (Stage) detailBtn.getScene().getWindow();
                stage.setScene(scene);
                stage.show();
            } catch (IOException e) { e.printStackTrace(); }
        });

        card.getChildren().addAll(iconLbl, nameLbl, priceLbl, timerLbl, badge, detailBtn);
        return card;
    }

    private void navigate(String fxml, int w, int h) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(loader.load(), w, h);
            Stage stage = (Stage) searchField.getScene().getWindow();
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }
}