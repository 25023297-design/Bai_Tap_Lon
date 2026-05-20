package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.BidTransaction;
import com.auction.model.user.Bidder;
import com.auction.pattern.AuctionManager;
import com.auction.pattern.AutoBidder;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    @FXML private TextField        depositField;
    @FXML private TextField        maxBidField;
    @FXML private TextField        incrementField;
    @FXML private ComboBox<String> autoBidAuctionCombo;

    @FXML private TableView<BidTransaction>             myBidTable;
    @FXML private TableColumn<BidTransaction, String>   histAuctionCol;
    @FXML private TableColumn<BidTransaction, String>   histAmountCol;
    @FXML private TableColumn<BidTransaction, String>   histStatusCol;
    @FXML private TableColumn<BidTransaction, String>   histTimeCol;

    @FXML private ListView<String> watchingList;

    private Bidder currentBidder;

    // FIX: Lưu các AutoBidder đang chạy để có thể hủy
    private final Map<String, AutoBidder> activeAutoBidders = new HashMap<>();

    private static final DateTimeFormatter DT_FMT =
            DateTimeFormatter.ofPattern("dd/MM HH:mm:ss");

    @FXML
    public void initialize() { setupBidHistoryTable(); }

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
            String display = switch (d.getValue().getStatus().toString()) {
                case "ACTIVE"    -> "🟢 Đang dẫn";
                case "OUTBID"    -> "🔴 Bị vượt";
                case "WON"       -> "🏆 Thắng";
                case "CANCELLED" -> "⚫ Đã hủy";
                default          -> d.getValue().getStatus().toString();
            };
            return new SimpleStringProperty(display);
        });
        // FIX: Hiển thị thời gian thực từ BidTransaction.getBidTime()
        histTimeCol.setCellValueFactory(d -> {
            var ts = d.getValue().getBidTime();
            return new SimpleStringProperty(ts != null ? ts.format(DT_FMT) : "—");
        });
        myBidTable.setStyle("-fx-background-color: transparent;" +
                "-fx-control-inner-background: #1a1a2e;" +
                "-fx-control-inner-background-alt: #16162a;");
    }

    private void refreshAll() {
        if (currentBidder == null) return;

        // FIX: Balance đọc từ object (persist qua serialization)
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

        autoBidAuctionCombo.getItems().clear();
        AuctionManager.getInstance().getAuctions().stream()
                .filter(a -> a.getStatus() == Auction.AuctionStatus.RUNNING)
                .forEach(a -> autoBidAuctionCombo.getItems().add(a.getId()));

        watchingList.getItems().clear();
        AuctionManager.getInstance().getAuctions().stream()
                .filter(a -> a.getStatus() == Auction.AuctionStatus.RUNNING)
                .forEach(a -> watchingList.getItems().add(
                        "⚡  Phiên #" + a.getId()
                                + "  —  " + String.format("%,.0f đ", a.getCurrentHighestBid())));
        if (watchingList.getItems().isEmpty())
            watchingList.getItems().add("Không có phiên nào đang chạy");
    }

    @FXML
    private void handleDeposit() {
        String input = depositField.getText().trim();
        if (input.isEmpty()) {
            setDepositMsg("⚠️ Nhập số tiền cần nạp!", false); return;
        }
        try {
            double amount = Double.parseDouble(input);
            if (amount <= 0) throw new NumberFormatException();
            currentBidder.deposit(amount);
            // FIX: saveData() ngay — balance không mất khi tắt app
            AuctionManager.getInstance().saveData();
            balanceLabel.setText(String.format("%,.0f đ", currentBidder.getBalance()));
            depositField.clear();
            setDepositMsg("✅ Đã nạp " + String.format("%,.0f đ", amount)
                    + "  |  Số dư: " + String.format("%,.0f đ", currentBidder.getBalance()), true);
        } catch (NumberFormatException e) {
            setDepositMsg("⚠️ Số tiền không hợp lệ!", false);
        }
    }

    @FXML
    private void handleSetAutoBid() {
        String auctionId = autoBidAuctionCombo.getValue();
        String maxStr    = maxBidField.getText().trim();
        String incStr    = incrementField.getText().trim();

        if (auctionId == null || maxStr.isEmpty() || incStr.isEmpty()) {
            setAutoBidMsg("⚠️ Vui lòng điền đầy đủ thông tin!", false); return;
        }
        try {
            double maxBid    = Double.parseDouble(maxStr);
            double increment = Double.parseDouble(incStr);

            Auction target = AuctionManager.getInstance().getAuctions().stream()
                    .filter(a -> a.getId().equals(auctionId)).findFirst().orElse(null);
            if (target == null) {
                setAutoBidMsg("⚠️ Không tìm thấy phiên!", false); return;
            }

            // FIX: Nếu đã có AutoBid cho phiên này, hủy cái cũ
            if (activeAutoBidders.containsKey(auctionId))
                target.removeObserver(activeAutoBidders.get(auctionId));

            AutoBidder autoBidder = new AutoBidder(
                    currentBidder.getId(), currentBidder.getFullName(),
                    maxBid, increment, target, currentBidder);
            target.addObserver(autoBidder);
            activeAutoBidders.put(auctionId, autoBidder); // FIX: lưu để hủy được

            setAutoBidMsg("✅ Auto-Bid bật — Phiên #" + auctionId
                    + "  Max: " + String.format("%,.0f đ", maxBid)
                    + "  Bước: " + String.format("%,.0f đ", increment), true);
            maxBidField.clear(); incrementField.clear();
        } catch (NumberFormatException e) {
            setAutoBidMsg("⚠️ Giá không hợp lệ!", false);
        }
    }

    /** FIX: Hủy Auto-Bid — remove observer khỏi auction */
    @FXML
    private void handleCancelAutoBid() {
        String auctionId = autoBidAuctionCombo.getValue();
        if (auctionId == null) {
            setAutoBidMsg("⚠️ Chọn phiên muốn hủy Auto-Bid!", false); return;
        }
        if (!activeAutoBidders.containsKey(auctionId)) {
            setAutoBidMsg("ℹ️ Không có Auto-Bid nào đang chạy cho phiên này.", true); return;
        }
        Auction target = AuctionManager.getInstance().getAuctions().stream()
                .filter(a -> a.getId().equals(auctionId)).findFirst().orElse(null);
        if (target != null) target.removeObserver(activeAutoBidders.get(auctionId));
        activeAutoBidders.remove(auctionId);
        setAutoBidMsg("🛑 Đã hủy Auto-Bid cho phiên #" + auctionId, true);
    }

    @FXML
    private void goToAuctionList() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/auctionsystem/auction-list-view.fxml"));
            Scene scene = new Scene(loader.load(), 1100, 700);
            AuctionListController ctrl = loader.getController();
            ctrl.setBidder(currentBidder);
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    private void handleLogout() { navigate("/auctionsystem/login-view.fxml", 900, 600); }

    // ── HELPERS ──────────────────────────────────────────────────────────

    private void setDepositMsg(String msg, boolean ok) {
        depositMsg.setText(msg);
        depositMsg.setStyle("-fx-font-size: 10; -fx-text-fill: " + (ok ? "#4ade80;" : "#f87171;"));
    }

    private void setAutoBidMsg(String msg, boolean ok) {
        autoBidMsg.setText(msg);
        autoBidMsg.setStyle("-fx-font-size: 11; -fx-text-fill: " + (ok ? "#4ade80;" : "#f87171;"));
    }

    private void navigate(String fxml, int w, int h) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(loader.load(),
                    LoginController.APP_WIDTH, LoginController.APP_HEIGHT);
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }
}