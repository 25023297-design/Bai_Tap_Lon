package com.auction.auctionsystem;

import com.auction.client.ServerClient;
import com.auction.model.Auction;
import com.auction.model.BidTransaction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.server.Response;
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
    @FXML private TextField depositField;

    @FXML private TableView<BidTransaction>           myBidTable;
    @FXML private TableColumn<BidTransaction, String> histAuctionCol;
    @FXML private TableColumn<BidTransaction, String> histAmountCol;
    @FXML private TableColumn<BidTransaction, String> histStatusCol;
    @FXML private TableColumn<BidTransaction, String> histTimeCol;

    @FXML private ListView<String> watchingList;

    private Bidder currentBidder;
    private List<Auction> cachedAuctions = List.of();
    private List<Item>    cachedItems    = List.of();

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss");

    @FXML
    public void initialize() { setupBidHistoryTable(); }

    public void setBidder(Bidder bidder) {
        this.currentBidder = bidder;
        welcomeLabel.setText("👤 " + bidder.getFullName());
        refreshAll();
    }

    @SuppressWarnings("unchecked")
    private void fetchData() {
        Response aResp = ServerClient.getInstance().send("GET_ALL_AUCTIONS");
        Response iResp = ServerClient.getInstance().send("GET_ALL_ITEMS");
        cachedAuctions = aResp.isSuccess() ? (List<Auction>) aResp.getData() : List.of();
        cachedItems    = iResp.isSuccess() ? (List<Item>)    iResp.getData() : List.of();
    }

    private void setupBidHistoryTable() {
        histAuctionCol.setCellValueFactory(d -> {
            String auctionId = d.getValue().getAuctionId();
            // Tìm tên item qua auction
            for (Auction a : cachedAuctions) {
                if (a.getId().equals(auctionId)) {
                    Item item = cachedItems.stream()
                            .filter(i -> i.getId().equals(a.getItemId()))
                            .findFirst().orElse(null);
                    if (item != null) return new SimpleStringProperty(item.getName());
                    break;
                }
            }
            return new SimpleStringProperty("Phiên #" + auctionId.substring(0, 6));
        });

        histAmountCol.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%,.0f đ", d.getValue().getAmount())));

        histStatusCol.setCellValueFactory(d -> {
            String display = switch (d.getValue().getStatus()) {
                case ACTIVE    -> "🏅 Đang dẫn đầu";
                case OUTBID    -> "🔴 Đã bị vượt";
                case WON       -> "🏆 Thắng phiên";
                case CANCELLED -> "⚫ Phiên bị hủy";
            };
            return new SimpleStringProperty(display);
        });

        histTimeCol.setCellValueFactory(d -> {
            var ts = d.getValue().getBidTime();
            return new SimpleStringProperty(ts != null ? ts.format(DT_FMT) : "—");
        });
    }

    @SuppressWarnings("unchecked")
    private void refreshAll() {
        if (currentBidder == null) return;
        fetchData();

        balanceLabel.setText(String.format("%,.0f đ", currentBidder.getBalance()));

        // Lấy bid history từ server
        Response bResp = ServerClient.getInstance().send("GET_BIDS_BY_BIDDER", currentBidder.getId());
        List<BidTransaction> myBids = bResp.isSuccess()
                ? (List<BidTransaction>) bResp.getData() : List.of();

        // Tính lại status đúng cho từng bid dựa trên thực tế:
        // - Lấy tất cả bids của từng phiên → bid cao nhất = ACTIVE/WON, còn lại = OUTBID
        // Không dựa vào status DB vì có thể chưa được MARK_ALL_OUTBID kịp
        java.util.Map<String, List<BidTransaction>> bidsByAuction = new java.util.HashMap<>();
        for (BidTransaction b : myBids) {
            bidsByAuction.computeIfAbsent(b.getAuctionId(), k -> new java.util.ArrayList<>()).add(b);
        }
        for (Auction a : cachedAuctions) {
            List<BidTransaction> auctionBids = bidsByAuction.get(a.getId());
            if (auctionBids == null) continue;

            // Fetch tất cả bids của phiên này để biết ai đang thực sự dẫn đầu
            Response allBidsResp = ServerClient.getInstance().send("GET_BIDS_BY_AUCTION", a.getId());
            double maxBid = 0;
            String leaderId = null;
            if (allBidsResp.isSuccess()) {
                List<BidTransaction> allBids = (List<BidTransaction>) allBidsResp.getData();
                for (BidTransaction b : allBids) {
                    if (b.getAmount() > maxBid) { maxBid = b.getAmount(); leaderId = b.getBidderId(); }
                }
            }
            boolean auctionEnded = a.getStatus() == Auction.AuctionStatus.FINISHED
                    || a.getStatus() == Auction.AuctionStatus.PAID
                    || a.getStatus() == Auction.AuctionStatus.CANCELLED;

            final double finalMax = maxBid;
            final String finalLeader = leaderId;
            for (BidTransaction myBid : auctionBids) {
                if (a.getStatus() == Auction.AuctionStatus.CANCELLED) {
                    myBid.setStatus(BidTransaction.BidStatus.CANCELLED);
                } else if (myBid.getAmount() < finalMax) {
                    // Có bid cao hơn → bị vượt
                    myBid.setStatus(BidTransaction.BidStatus.OUTBID);
                } else if (myBid.getAmount() == finalMax) {
                    // Bid cao nhất: WON nếu phiên đã kết thúc, ACTIVE nếu còn chạy
                    if (auctionEnded && currentBidder.getId().equals(finalLeader)) {
                        myBid.setStatus(BidTransaction.BidStatus.WON);
                    } else {
                        myBid.setStatus(BidTransaction.BidStatus.ACTIVE);
                    }
                }
            }
        }

        long won    = myBids.stream().filter(b -> b.getStatus() == BidTransaction.BidStatus.WON).count();
        long active = myBids.stream().filter(b -> b.getStatus() == BidTransaction.BidStatus.ACTIVE).count();

        wonLabel.setText(String.valueOf(won));
        activeLabel.setText(String.valueOf(active));
        totalBidsLabel.setText(String.valueOf(myBids.size()));
        historyCountLabel.setText(myBids.size() + " lần");
        myBidTable.getItems().setAll(myBids);

        if (watchingList != null) watchingList.getItems().clear();
        cachedAuctions.stream()
                .filter(a -> a.getStatus() == Auction.AuctionStatus.RUNNING)
                .forEach(a -> { if (watchingList == null) return;
                    Item item = cachedItems.stream()
                            .filter(i -> i.getId().equals(a.getItemId()))
                            .findFirst().orElse(null);
                    String name = item != null ? item.getName() : "Phiên #" + a.getId();
                    watchingList.getItems().add(
                            "⚡  " + name + "  —  " + String.format("%,.0f đ", a.getCurrentHighestBid()));
                });
        if (watchingList != null && watchingList.getItems().isEmpty())
            watchingList.getItems().add("Không có phiên nào đang chạy");
    }

    @FXML
    private void handleDeposit() {
        if (depositField == null) return;
        String input = depositField.getText().trim();
        if (input.isEmpty()) { setMsg("⚠️ Nhập số tiền cần nạp!", false); return; }
        try {
            double amount = Double.parseDouble(input.replaceAll("[^0-9.]", ""));
            if (amount <= 0) throw new NumberFormatException();
            currentBidder.deposit(amount);
            // Cập nhật số dư qua server
            ServerClient.getInstance().send("UPDATE_BALANCE", currentBidder.getId(), currentBidder.getBalance());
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