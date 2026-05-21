package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.BidTransaction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.pattern.AuctionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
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

    @FXML private TextField        depositField;

    @FXML private TableView<BidTransaction>           myBidTable;
    @FXML private TableColumn<BidTransaction, String> histAuctionCol;
    @FXML private TableColumn<BidTransaction, String> histAmountCol;
    @FXML private TableColumn<BidTransaction, String> histStatusCol;
    @FXML private TableColumn<BidTransaction, String> histTimeCol;

    @FXML private ListView<String> watchingList;

    private Bidder currentBidder;

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss");

    @FXML
    public void initialize() { setupBidHistoryTable(); }

    public void setBidder(Bidder bidder) {
        this.currentBidder = bidder;
        welcomeLabel.setText("👤 " + bidder.getFullName());
        refreshAll();
    }

    private void setupBidHistoryTable() {
        // FIX: Hiển thị tên sản phẩm thay vì ID phiên thô
        histAuctionCol.setCellValueFactory(d -> {
            String auctionId = d.getValue().getAuctionId();
            // Tìm tên item từ auction
            String display = "Phiên #" + auctionId;
            for (Auction a : AuctionManager.getInstance().getAuctions()) {
                if (a.getId().equals(auctionId)) {
                    Item item = AuctionManager.getInstance().findItemById(a.getItemId());
                    if (item != null) display = item.getName();
                    break;
                }
            }
            return new SimpleStringProperty(display);
        });

        histAmountCol.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%,.0f đ", d.getValue().getAmount())));

        histStatusCol.setCellValueFactory(d -> {
            String display = switch (d.getValue().getStatus().toString()) {
                case "ACTIVE"    -> "🟢 Đang dẫn";
                case "OUTBID"    -> "🔴 Bị vượt";
                case "WON"       -> "🏆 Thắng";
                case "CANCELLED" -> "⚫ Đã hủy";
                default          -> d.getValue().getStatus().toString();
            };
            return new SimpleStringProperty(display);
        });

        // FIX: Thời gian thực từ BidTransaction.getBidTime()
        histTimeCol.setCellValueFactory(d -> {
            var ts = d.getValue().getBidTime();
            return new SimpleStringProperty(ts != null ? ts.format(DT_FMT) : "—");
        });
    }

    private void refreshAll() {
        if (currentBidder == null) return;

        balanceLabel.setText(String.format("%,.0f đ", currentBidder.getBalance()));

        List<BidTransaction> myBids = AuctionManager.getInstance().getAuctions().stream()
                .flatMap(a -> a.getBidHistory().stream())
                .filter(b -> b.getBidderId().equals(currentBidder.getId()))
                .collect(Collectors.toList());

        long won    = myBids.stream().filter(b -> b.getStatus() == BidTransaction.BidStatus.WON).count();
        long active = myBids.stream().filter(b -> b.getStatus() == BidTransaction.BidStatus.ACTIVE).count();

        wonLabel.setText(String.valueOf(won));
        activeLabel.setText(String.valueOf(active));
        totalBidsLabel.setText(String.valueOf(myBids.size()));
        historyCountLabel.setText(myBids.size() + " lần");
        myBidTable.getItems().setAll(myBids);

        // FIX: Watching list hiển thị tên sản phẩm thật
        watchingList.getItems().clear();
        AuctionManager.getInstance().getAuctions().stream()
                .filter(a -> a.getStatus() == Auction.AuctionStatus.RUNNING)
                .forEach(a -> {
                    Item item = AuctionManager.getInstance().findItemById(a.getItemId());
                    String name = item != null ? item.getName() : "Phiên #" + a.getId();
                    watchingList.getItems().add(
                            "⚡  " + name + "  —  " + String.format("%,.0f đ", a.getCurrentHighestBid()));
                });
        if (watchingList.getItems().isEmpty())
            watchingList.getItems().add("Không có phiên nào đang chạy");
    }

    @FXML
    private void handleDeposit() {
        if (depositField == null) return;
        String input = depositField.getText().trim();
        if (input.isEmpty()) {
            setMsg("⚠️ Nhập số tiền cần nạp!", false); return;
        }
        try {
            double amount = Double.parseDouble(input.replaceAll("[^0-9.]", ""));
            if (amount <= 0) throw new NumberFormatException();
            currentBidder.deposit(amount);
            // FIX: saveData() để balance không mất khi tắt app
            AuctionManager.getInstance().saveData();
            balanceLabel.setText(String.format("%,.0f đ", currentBidder.getBalance()));
            depositField.clear();
            setMsg("✅ Đã nạp " + String.format("%,.0f đ", amount)
                    + "  |  Số dư: " + String.format("%,.0f đ", currentBidder.getBalance()), true);
        } catch (NumberFormatException e) {
            setMsg("⚠️ Số tiền không hợp lệ!", false);
        }
    }

    @FXML
    private void goToAuctionList() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/auctionsystem/auction-list-view.fxml"));
            Scene scene = new Scene(loader.load(), 1100, 700);
            AuctionListController ctrl = loader.getController();
            ctrl.setBidder(currentBidder);
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/auctionsystem/login-view.fxml"));
            Scene scene = new Scene(loader.load(), LoginController.APP_WIDTH, LoginController.APP_HEIGHT);
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void setMsg(String msg, boolean ok) {
        if (depositMsg != null) {
            depositMsg.setText(msg);
            depositMsg.setStyle("-fx-font-size: 11; -fx-text-fill: " + (ok ? "#2e7d32;" : "#e53935;"));
        }
    }
}