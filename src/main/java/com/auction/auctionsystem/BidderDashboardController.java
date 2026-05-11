package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.BidTransaction;
import com.auction.model.user.Bidder;
import com.auction.pattern.AuctionManager;
import com.auction.pattern.AutoBidder;
import javafx.beans.property.SimpleStringProperty;
import com.auction.auctionsystem.LoginController;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class BidderDashboardController {

    @FXML private Label welcomeLabel;
    @FXML private Label balanceLabel;
    @FXML private Label wonLabel;
    @FXML private Label activeLabel;
    @FXML private Label totalBidsLabel;
    @FXML private Label historyCountLabel;
    @FXML private Label depositMsg;
    @FXML private Label autoBidMsg;

    @FXML private TextField depositField;
    @FXML private TextField maxBidField;
    @FXML private TextField incrementField;

    @FXML private ComboBox<String> autoBidAuctionCombo;

    @FXML private TableView<BidTransaction> myBidTable;
    @FXML private TableColumn<BidTransaction, String> histAuctionCol;
    @FXML private TableColumn<BidTransaction, String> histAmountCol;
    @FXML private TableColumn<BidTransaction, String> histStatusCol;
    @FXML private TableColumn<BidTransaction, String> histTimeCol;

    @FXML private ListView<String> watchingList;

    private Bidder currentBidder;

    @FXML
    public void initialize() {
        setupBidHistoryTable();
    }

    /** Called from LoginController after loading FXML */
    public void setBidder(Bidder bidder) {
        this.currentBidder = bidder;
        welcomeLabel.setText("👤 " + bidder.getFullName());
        refreshAll();
    }

    private void setupBidHistoryTable() {
        histAuctionCol.setCellValueFactory(d ->
                new SimpleStringProperty("Phiên #" + d.getValue().getAuctionId()));
        histAmountCol.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%,.0f đ", d.getValue().getAmount())));
        histStatusCol.setCellValueFactory(d -> {
            String status = d.getValue().getStatus().toString();
            String display = switch (status) {
                case "ACTIVE"   -> "🟢 Đang dẫn";
                case "OUTBID"   -> "🔴 Bị vượt";
                case "WON"      -> "🏆 Thắng";
                case "CANCELLED"-> "⚫ Đã hủy";
                default         -> status;
            };
            return new SimpleStringProperty(display);
        });
        histTimeCol.setCellValueFactory(d ->
                new SimpleStringProperty("Vừa xong"));

        // Style the table
        myBidTable.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-text-fill: white;" +
                        "-fx-control-inner-background: #1a1a2e;" +
                        "-fx-control-inner-background-alt: #16162a;"
        );
    }

    private void refreshAll() {
        if (currentBidder == null) return;

        // Update balance
        balanceLabel.setText(String.format("%,.0f đ", currentBidder.getBalance()));

        // Collect all my bids from all auctions
        List<BidTransaction> myBids = AuctionManager.getInstance().getAuctions().stream()
                .flatMap(a -> a.getBidHistory().stream())
                .filter(b -> b.getBidderId().equals(currentBidder.getId()))
                .collect(Collectors.toList());

        // Stats
        long won    = myBids.stream().filter(b -> b.getStatus() == BidTransaction.BidStatus.WON).count();
        long active = myBids.stream().filter(b -> b.getStatus() == BidTransaction.BidStatus.ACTIVE).count();

        wonLabel.setText(String.valueOf(won));
        activeLabel.setText(String.valueOf(active));
        totalBidsLabel.setText(String.valueOf(myBids.size()));
        historyCountLabel.setText(myBids.size() + " lần");

        // Populate bid history table
        myBidTable.getItems().setAll(myBids);

        // Populate auction combo for auto-bid
        autoBidAuctionCombo.getItems().clear();
        AuctionManager.getInstance().getAuctions().stream()
                .filter(a -> a.getStatus() == Auction.AuctionStatus.RUNNING)
                .forEach(a -> autoBidAuctionCombo.getItems().add(a.getId()));

        // Populate watching list
        watchingList.getItems().clear();
        AuctionManager.getInstance().getAuctions().stream()
                .filter(a -> a.getStatus() == Auction.AuctionStatus.RUNNING)
                .forEach(a -> watchingList.getItems().add(
                        "⚡  Phiên #" + a.getId()
                                + "  —  " + String.format("%,.0f đ", a.getCurrentHighestBid())
                ));
        if (watchingList.getItems().isEmpty()) {
            watchingList.getItems().add("Không có phiên nào đang chạy");
        }
    }

    @FXML
    private void handleDeposit() {
        String input = depositField.getText().trim();
        if (input.isEmpty()) {
            depositMsg.setText("⚠️ Nhập số tiền cần nạp!");
            depositMsg.setStyle("-fx-font-size: 10; -fx-text-fill: #f87171;");
            return;
        }
        try {
            double amount = Double.parseDouble(input);
            if (amount <= 0) throw new NumberFormatException();
            currentBidder.deposit(amount);
            balanceLabel.setText(String.format("%,.0f đ", currentBidder.getBalance()));
            depositField.clear();
            depositMsg.setText("✅ Đã nạp " + String.format("%,.0f đ", amount));
            depositMsg.setStyle("-fx-font-size: 10; -fx-text-fill: #4ade80;");
        } catch (NumberFormatException e) {
            depositMsg.setText("⚠️ Số tiền không hợp lệ!");
            depositMsg.setStyle("-fx-font-size: 10; -fx-text-fill: #f87171;");
        }
    }

    @FXML
    private void handleSetAutoBid() {
        String auctionId = autoBidAuctionCombo.getValue();
        String maxStr    = maxBidField.getText().trim();
        String incStr    = incrementField.getText().trim();

        if (auctionId == null || maxStr.isEmpty() || incStr.isEmpty()) {
            autoBidMsg.setText("⚠️ Vui lòng điền đầy đủ thông tin!");
            autoBidMsg.setStyle("-fx-font-size: 11; -fx-text-fill: #f87171;");
            return;
        }

        try {
            double maxBid     = Double.parseDouble(maxStr);
            double increment  = Double.parseDouble(incStr);

            // Find the auction
            Auction target = AuctionManager.getInstance().getAuctions().stream()
                    .filter(a -> a.getId().equals(auctionId))
                    .findFirst().orElse(null);

            if (target == null) {
                autoBidMsg.setText("⚠️ Không tìm thấy phiên đấu giá!");
                autoBidMsg.setStyle("-fx-font-size: 11; -fx-text-fill: #f87171;");
                return;
            }

            // Register auto-bidder as observer
            AutoBidder autoBidder = new AutoBidder(
                    currentBidder.getId(),
                    currentBidder.getFullName(),
                    maxBid, increment, target, currentBidder
            );
            target.addObserver(autoBidder);

            autoBidMsg.setText("✅ Auto-Bid đã bật cho phiên #" + auctionId
                    + "\n   Tối đa: " + String.format("%,.0f đ", maxBid)
                    + " | Bước: " + String.format("%,.0f đ", increment));
            autoBidMsg.setStyle("-fx-font-size: 11; -fx-text-fill: #4ade80;");

            maxBidField.clear();
            incrementField.clear();

        } catch (NumberFormatException e) {
            autoBidMsg.setText("⚠️ Giá không hợp lệ!");
            autoBidMsg.setStyle("-fx-font-size: 11; -fx-text-fill: #f87171;");
        }
    }
    @FXML
    private void goToAuctionList() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/auctionsystem/auction-list-view.fxml"));
            Scene scene = new Scene(loader.load(), 1100, 700);
            AuctionListController ctrl = loader.getController();
            ctrl.setBidder(currentBidder);   // ← thêm dòng này
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleLogout() {
        navigate("/auctionsystem/login-view.fxml", 900, 600);
    }

    private void navigate(String fxml, int w, int h) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(loader.load(), LoginController.APP_WIDTH, LoginController.APP_HEIGHT);
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}