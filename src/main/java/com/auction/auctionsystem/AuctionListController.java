package com.auction.auctionsystem;

import com.auction.auctionsystem.AuctionDetailController;
import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;
import com.auction.client.ServerClient;
import com.auction.server.Response;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AuctionListController {

    @FXML private FlowPane  auctionGrid;
    @FXML private TextField searchField;

    private Bidder currentBidder;
    private Seller currentSeller;
    private String currentRole = "BIDDER";

    private Timeline refreshTimer;

    private static final java.util.Map<String, String> CATEGORY_ICONS = java.util.Map.of(
            "Electronics", "💻", "Art", "🖼️", "Vehicle", "🚗");

    @FXML
    public void initialize() {
        loadAuctionCards(null, null);
        searchField.textProperty().addListener((obs, o, n) -> loadAuctionCards(n, null));

        refreshTimer = new Timeline(new KeyFrame(Duration.seconds(2), e ->
                Platform.runLater(() -> loadAuctionCards(searchField.getText(), null))));
        refreshTimer.setCycleCount(Timeline.INDEFINITE);
        refreshTimer.play();
    }

    public void setBidder(Bidder bidder) { this.currentBidder = bidder; this.currentRole = "BIDDER"; }
    public void setSeller(Seller seller) { this.currentSeller = seller; this.currentRole = "SELLER"; }
    public void setRole(String role)     { this.currentRole = role; }

    @FXML private void handleLogout() {
        if (refreshTimer != null) refreshTimer.stop();
        navigate("/auctionsystem/login-view.fxml", 900, 600);
    }
    @FXML private void filterAll()      { loadAuctionCards(searchField.getText(), null); }
    @FXML private void filterRunning()  { loadAuctionCards(searchField.getText(), Auction.AuctionStatus.RUNNING); }
    @FXML private void filterUpcoming() { loadAuctionCards(searchField.getText(), Auction.AuctionStatus.OPEN); }
    @FXML private void filterFinished() { loadAuctionCards(searchField.getText(), Auction.AuctionStatus.FINISHED); }

    @FXML
    private void goToDashboard() {
        if (refreshTimer != null) refreshTimer.stop();
        if ("SELLER".equals(currentRole)) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/auctionsystem/seller-view.fxml"));
                Scene scene = new Scene(loader.load(), 1100, 700);
                SellerController ctrl = loader.getController();
                if (currentSeller != null) ctrl.setSeller(currentSeller);
                Stage stage = (Stage) searchField.getScene().getWindow();
                stage.setScene(scene); stage.show();
            } catch (IOException e) { e.printStackTrace(); }
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/auctionsystem/bidder-dashboard-view.fxml"));
            Scene scene = new Scene(loader.load(), 1200, 750);
            BidderDashboardController ctrl = loader.getController();
            if (currentBidder != null) ctrl.setBidder(currentBidder);
            Stage stage = (Stage) searchField.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }

    @SuppressWarnings("unchecked")
    private void loadAuctionCards(String keyword, Auction.AuctionStatus filterStatus) {
        auctionGrid.getChildren().clear();
        Response aResp = ServerClient.getInstance().send("GET_ALL_AUCTIONS");
        Response iResp = ServerClient.getInstance().send("GET_ALL_ITEMS");
        Response uResp = ServerClient.getInstance().send("GET_ALL_USERS");
        List<Auction> auctions = aResp.isSuccess() ? (List<Auction>) aResp.getData() : List.of();
        List<Item>    items    = iResp.isSuccess() ? (List<Item>)    iResp.getData() : List.of();
        List<User>    users    = uResp.isSuccess() ? (List<User>)    uResp.getData() : List.of();
        String kw = (keyword == null) ? "" : keyword.toLowerCase().trim();

        List<VBox> cards = new ArrayList<>();
        for (Auction auction : auctions) {
            Item item = items.stream()
                    .filter(i -> i.getId().equals(auction.getItemId()))
                    .findFirst().orElse(null);
            if (filterStatus != null && auction.getStatus() != filterStatus) continue;
            String itemName = (item != null) ? item.getName() : "";
            String category = (item != null) ? item.getClass().getSimpleName() : "";
            if (!kw.isEmpty() && !itemName.toLowerCase().contains(kw)
                    && !category.toLowerCase().contains(kw)) continue;
            cards.add(createCard(auction, item, users));
        }

        if (cards.isEmpty()) {
            Label noResult = new Label(auctions.isEmpty()
                    ? "Chưa có phiên nào.\nSeller hãy đăng sản phẩm!"
                    : "Không tìm thấy sản phẩm phù hợp!");
            noResult.setWrapText(true);
            noResult.setStyle("-fx-font-size: 15; -fx-text-fill: #888; -fx-padding: 60; -fx-text-alignment: center;");
            auctionGrid.getChildren().add(noResult);
        } else {
            auctionGrid.getChildren().addAll(cards);
        }
    }

    private VBox createCard(Auction auction, Item item, List<User> allUsers) {
        String category = (item != null) ? item.getClass().getSimpleName() : "Khác";
        String icon     = CATEGORY_ICONS.getOrDefault(category, "📦");
        String name     = (item != null) ? item.getName() : "Sản phẩm";
        String price    = String.format("%,.0f đ", auction.getCurrentHighestBid());
        String desc     = (item != null) ? item.getDescription() : "";

        String sellerName = allUsers.stream()
                .filter(u -> u.getId().equals(auction.getSellerId()))
                .map(User::getFullName).findFirst().orElse("Người bán");

        String timerText; String statusKey;
        switch (auction.getStatus()) {
            case RUNNING -> {
                long secs = java.time.Duration.between(LocalDateTime.now(), auction.getEndTime()).getSeconds();
                timerText = secs > 0 ? String.format("%02d:%02d:%02d", secs/3600, (secs%3600)/60, secs%60) : "00:00:00";
                statusKey = "RUNNING";
            }
            case OPEN     -> { timerText = "Sắp bắt đầu"; statusKey = "UPCOMING"; }
            case FINISHED, PAID -> { timerText = "Đã kết thúc"; statusKey = "FINISHED"; }
            default -> { timerText = auction.getStatus().toString(); statusKey = "FINISHED"; }
        }

        VBox card = new VBox(10);
        card.setPrefWidth(230);
        card.setPadding(new Insets(18));
        card.setAlignment(Pos.CENTER);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 14;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.10), 12, 0, 0, 4);" +
                "-fx-cursor: hand;");

        if (item != null && item.getImagePath() != null && !item.getImagePath().isEmpty()) {
            try {
                ImageView iv = new ImageView(new Image(item.getImagePath(), 180, 120, true, true));
                iv.setStyle("-fx-background-radius: 10;");
                card.getChildren().add(iv);
            } catch (Exception ex) {
                Label iconLbl = new Label(icon); iconLbl.setStyle("-fx-font-size: 44;");
                card.getChildren().add(iconLbl);
            }
        } else {
            Label iconLbl = new Label(icon); iconLbl.setStyle("-fx-font-size: 44;");
            card.getChildren().add(iconLbl);
        }

        Label nameLbl = new Label(name);
        nameLbl.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #1a1a2e;");
        nameLbl.setWrapText(true); nameLbl.setMaxWidth(200);

        Label sellerLbl = new Label("👤 " + sellerName);
        sellerLbl.setStyle("-fx-font-size: 10; -fx-text-fill: #888;");

        Label priceLbl = new Label(price);
        priceLbl.setStyle("-fx-font-size: 15; -fx-text-fill: #f0a500; -fx-font-weight: bold;");

        Label timerLbl = new Label("⏱ " + timerText);
        timerLbl.setStyle("-fx-font-size: 11; -fx-text-fill: " + ("RUNNING".equals(statusKey) ? "#e53935;" : "#888;"));

        Label badge = new Label();
        switch (statusKey) {
            case "RUNNING"  -> { badge.setText("🟢 Đang diễn ra"); badge.setStyle("-fx-background-color: #e8f5e9; -fx-text-fill: #2e7d32; -fx-padding: 3 10; -fx-background-radius: 10; -fx-font-size: 11;"); }
            case "UPCOMING" -> { badge.setText("🔵 Sắp bắt đầu"); badge.setStyle("-fx-background-color: #e3f2fd; -fx-text-fill: #1565c0; -fx-padding: 3 10; -fx-background-radius: 10; -fx-font-size: 11;"); }
            default         -> { badge.setText("⚫ Đã kết thúc"); badge.setStyle("-fx-background-color: #f5f5f5; -fx-text-fill: #666; -fx-padding: 3 10; -fx-background-radius: 10; -fx-font-size: 11;"); }
        }

        Button detailBtn = new Button("Xem chi tiết →");
        detailBtn.setPrefWidth(190);
        detailBtn.setStyle("-fx-background-color: #1a1a2e; -fx-text-fill: white;" +
                "-fx-background-radius: 8; -fx-padding: 9; -fx-cursor: hand; -fx-font-size: 12;");

        final String[] cardData = { icon, name, price, timerText, statusKey, category, sellerName, desc };
        final Auction finalAuction = auction;

        detailBtn.setOnAction(event -> {
            if (refreshTimer != null) refreshTimer.stop();
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/auctionsystem/auction-detail-view.fxml"));
                Scene scene = new Scene(loader.load(), 1200, 750);
                AuctionDetailController ctrl = loader.getController();
                ctrl.setData(cardData);
                if (currentBidder != null) ctrl.setBidder(currentBidder);
                if (!"BIDDER".equals(currentRole)) ctrl.setReadOnly(currentRole);
                ctrl.setAuction(finalAuction);
                Stage stage = (Stage) detailBtn.getScene().getWindow();
                stage.setScene(scene); stage.show();
            } catch (IOException e) { e.printStackTrace(); }
        });

        card.getChildren().addAll(nameLbl, sellerLbl, priceLbl, timerLbl, badge, detailBtn);
        return card;
    }

    private void navigate(String fxml, int w, int h) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(loader.load(), w, h);
            Stage stage = (Stage) searchField.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }
}