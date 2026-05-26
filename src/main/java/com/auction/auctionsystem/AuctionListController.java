package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import java.io.ByteArrayInputStream;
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
import java.util.Map;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.HashSet;

public class AuctionListController {

    @FXML private FlowPane  auctionGrid;
    @FXML private TextField searchField;

    // Nút filter — dùng để highlight active
    @FXML private Button btnAll;
    @FXML private Button btnRunning;
    @FXML private Button btnUpcoming;
    @FXML private Button btnFinished;

    private Bidder currentBidder;
    private Seller currentSeller;
    private String currentRole = "BIDDER";

    // Filter hiện tại: null = tất cả, "RUNNING", "UPCOMING", "FINISHED"
    private String activeFilter = null;

    private Timeline refreshTimer;

    // Cache trạng thái cũ để phát hiện thay đổi — tránh rebuild toàn bộ grid
    // Key = auctionId, Value = statusKey + "|" + price
    private final Map<String, String> lastCardState = new HashMap<>();
    // Map auctionId -> card VBox để update từng card thay vì rebuild all
    private final Map<String, VBox> cardMap = new LinkedHashMap<>();
    // Cache dữ liệu hiện tại để countdown tick có thể update label mà không cần fetch
    private final Map<String, Label> timerLabelMap = new HashMap<>();
    private final Map<String, Label> priceLabelMap = new HashMap<>();
    private final Map<String, Label> badgeLabelMap = new HashMap<>();
    private final Map<String, Auction> auctionCache = new HashMap<>();

    // Countdown tick mỗi giây — chỉ update label, không fetch server
    private Timeline countdownTick;

    private static final java.util.Map<String, String> CATEGORY_ICONS = java.util.Map.of(
            "Electronics", "💻", "Art", "🖼️", "Vehicle", "🚗");

    private static final String STYLE_ACTIVE =
            "-fx-background-color: #1a1a2e; -fx-text-fill: white;" +
                    "-fx-background-radius: 20; -fx-padding: 6 16; -fx-cursor: hand;";
    private static final String STYLE_INACTIVE =
            "-fx-background-color: white; -fx-text-fill: #333;" +
                    "-fx-background-radius: 20; -fx-padding: 6 16;" +
                    "-fx-border-color: #ddd; -fx-border-radius: 20; -fx-cursor: hand;";

    @FXML
    public void initialize() {
        loadCards();
        searchField.textProperty().addListener((obs, o, n) -> loadCards());

        // Refresh mỗi 1 giây — chạy server calls trên background thread
        // Chỉ update UI khi có thay đổi thực sự
        refreshTimer = new Timeline(new KeyFrame(Duration.seconds(1), e ->
                new Thread(this::checkAndUpdateCards, "auction-refresh").start()));
        refreshTimer.setCycleCount(Timeline.INDEFINITE);
        refreshTimer.play();

        // Countdown tick mỗi giây — chỉ update label đếm ngược, không fetch server
        countdownTick = new Timeline(new KeyFrame(Duration.seconds(1), e ->
                Platform.runLater(this::tickCountdowns)));
        countdownTick.setCycleCount(Timeline.INDEFINITE);
        countdownTick.play();
    }

    public void setBidder(Bidder bidder) { this.currentBidder = bidder; this.currentRole = "BIDDER"; }
    public void setSeller(Seller seller) { this.currentSeller = seller; this.currentRole = "SELLER"; }
    public void setRole(String role)     { this.currentRole = role; }

    @FXML private void handleLogout() {
        if (refreshTimer != null) refreshTimer.stop();
        if (countdownTick != null) countdownTick.stop();
        navigate("/auctionsystem/login-view.fxml", 900, 600);
    }

    // ── Filter actions ────────────────────────────────────────────────────

    @FXML private void filterAll() {
        activeFilter = null;
        updateFilterHighlight();
        loadCards();
    }

    @FXML private void filterRunning() {
        activeFilter = "RUNNING";
        updateFilterHighlight();
        loadCards();
    }

    @FXML private void filterUpcoming() {
        activeFilter = "UPCOMING";
        updateFilterHighlight();
        loadCards();
    }

    @FXML private void filterFinished() {
        activeFilter = "FINISHED";
        updateFilterHighlight();
        loadCards();
    }

    /** Di chuyển highlight tới nút đang active */
    private void updateFilterHighlight() {
        if (btnAll      != null) btnAll.setStyle(activeFilter == null        ? STYLE_ACTIVE : STYLE_INACTIVE);
        if (btnRunning  != null) btnRunning.setStyle("RUNNING".equals(activeFilter)  ? STYLE_ACTIVE : STYLE_INACTIVE);
        if (btnUpcoming != null) btnUpcoming.setStyle("UPCOMING".equals(activeFilter) ? STYLE_ACTIVE : STYLE_INACTIVE);
        if (btnFinished != null) btnFinished.setStyle("FINISHED".equals(activeFilter) ? STYLE_ACTIVE : STYLE_INACTIVE);
    }

    // ── Dashboard nav ─────────────────────────────────────────────────────

    @FXML
    private void goToDashboard() {
        if (refreshTimer != null) refreshTimer.stop();
        if (countdownTick != null) countdownTick.stop();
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

    // ── Tick countdown — chỉ update label, không fetch server ────────────

    private void tickCountdowns() {
        for (Map.Entry<String, Auction> entry : auctionCache.entrySet()) {
            String aId = entry.getKey();
            Auction a = entry.getValue();
            Label timerLbl = timerLabelMap.get(aId);
            if (timerLbl == null) continue;

            String statusKey = resolveStatusKeyLocal(a);
            if ("RUNNING".equals(statusKey) && a.getEndTime() != null) {
                long secs = java.time.Duration.between(LocalDateTime.now(), a.getEndTime()).getSeconds();
                if (secs > 0) {
                    timerLbl.setText("⏱ " + String.format("%02d:%02d:%02d", secs / 3600, (secs % 3600) / 60, secs % 60));
                } else {
                    timerLbl.setText("⏱ 00:00:00");
                }
            } else if ("UPCOMING".equals(statusKey) && a.getStartTime() != null) {
                long secs = java.time.Duration.between(LocalDateTime.now(), a.getStartTime()).getSeconds();
                if (secs > 0) {
                    timerLbl.setText("⏱ " + String.format("%02d:%02d:%02d", secs / 3600, (secs % 3600) / 60, secs % 60));
                } else {
                    timerLbl.setText("⏱ 00:00:00");
                }
            }
        }
    }

    /**
     * Resolve status từ dữ liệu local (không persist lên server).
     * Dùng cho countdown tick — không thay đổi object.
     */
    private String resolveStatusKeyLocal(Auction auction) {
        switch (auction.getStatus()) {
            case RUNNING -> {
                if (auction.getEndTime() != null && LocalDateTime.now().isAfter(auction.getEndTime())) {
                    return "FINISHED";
                }
                return "RUNNING";
            }
            case OPEN -> {
                if (auction.getStartTime() != null && LocalDateTime.now().isAfter(auction.getStartTime())) {
                    return "RUNNING";
                }
                return "UPCOMING";
            }
            case FINISHED, PAID -> { return "FINISHED"; }
            default              -> { return "FINISHED"; }
        }
    }

    // ── Load cards lần đầu (full rebuild) ────────────────────────────────

    @SuppressWarnings("unchecked")
    private void loadCards() {
        Response aResp = ServerClient.getInstance().send("GET_ALL_AUCTIONS");
        Response iResp = ServerClient.getInstance().send("GET_ALL_ITEMS");
        Response uResp = ServerClient.getInstance().send("GET_ALL_USERS");
        List<Auction> auctions = aResp.isSuccess() ? (List<Auction>) aResp.getData() : List.of();
        List<Item>    items    = iResp.isSuccess() ? (List<Item>)    iResp.getData() : List.of();
        List<User>    users    = uResp.isSuccess() ? (List<User>)    uResp.getData() : List.of();

        String kw = searchField.getText() == null ? "" : searchField.getText().toLowerCase().trim();
        List<VBox> cards = new ArrayList<>();
        Map<String, String> newState = new HashMap<>();
        Map<String, Auction> newCache = new HashMap<>();

        for (Auction auction : auctions) {
            Item item = items.stream()
                    .filter(i -> i.getId().equals(auction.getItemId()))
                    .findFirst().orElse(null);

            String statusKey = resolveStatusKey(auction);

            if (activeFilter != null && !activeFilter.equals(statusKey)) continue;

            String itemName = (item != null) ? item.getName() : "";
            String category = (item != null) ? item.getClass().getSimpleName() : "";
            if (!kw.isEmpty() && !itemName.toLowerCase().contains(kw)
                    && !category.toLowerCase().contains(kw)) continue;

            // Lấy giá mới nhất
            double latestPrice = auction.getCurrentHighestBid();
            try {
                Response bResp = ServerClient.getInstance().send("GET_BIDS_BY_AUCTION", auction.getId());
                if (bResp.isSuccess()) {
                    @SuppressWarnings("unchecked")
                    List<com.auction.model.BidTransaction> bids =
                            (List<com.auction.model.BidTransaction>) bResp.getData();
                    if (!bids.isEmpty()) {
                        latestPrice = bids.stream()
                                .mapToDouble(com.auction.model.BidTransaction::getAmount)
                                .max().orElse(latestPrice);
                        auction.setCurrentHighestBid(latestPrice);
                    }
                }
            } catch (Exception ignored) {}

            String stateKey = statusKey + "|" + (long) latestPrice;
            newState.put(auction.getId(), stateKey);
            newCache.put(auction.getId(), auction);

            VBox card = createCard(auction, item, users, statusKey);
            cardMap.put(auction.getId(), card);
            cards.add(card);
        }

        final boolean empty = cards.isEmpty();
        final boolean noAuctions = auctions.isEmpty();
        final Map<String, String> finalState = newState;
        final Map<String, Auction> finalCache = newCache;
        final List<VBox> finalCards = cards;

        Platform.runLater(() -> {
            lastCardState.clear();
            lastCardState.putAll(finalState);
            auctionCache.clear();
            auctionCache.putAll(finalCache);

            auctionGrid.getChildren().clear();
            if (empty) {
                Label noResult = new Label(noAuctions
                        ? "Chưa có phiên nào.\nSeller hãy đăng sản phẩm!"
                        : "Không có phiên nào trong danh mục này.");
                noResult.setWrapText(true);
                noResult.setStyle("-fx-font-size: 15; -fx-text-fill: #888; -fx-padding: 60; -fx-text-alignment: center;");
                auctionGrid.getChildren().add(noResult);
            } else {
                auctionGrid.getChildren().addAll(finalCards);
            }
        });
    }

    // ── Check & update — chỉ fetch trạng thái, cập nhật khi thay đổi ──

    @SuppressWarnings("unchecked")
    private void checkAndUpdateCards() {
        Response aResp = ServerClient.getInstance().send("GET_ALL_AUCTIONS");
        if (!aResp.isSuccess()) return;
        List<Auction> auctions = (List<Auction>) aResp.getData();

        boolean structureChanged = false; // true nếu cần rebuild (card mới/mất/filter đổi)
        Map<String, String> newState = new HashMap<>();
        Map<String, Auction> newCache = new HashMap<>();

        // Kiểm tra xem có card nào thay đổi trạng thái/giá không
        List<String> changedIds = new ArrayList<>();
        List<String> newIds = new ArrayList<>();

        String kw = searchField.getText() == null ? "" : searchField.getText().toLowerCase().trim();

        for (Auction auction : auctions) {
            String statusKey = resolveStatusKey(auction);
            if (activeFilter != null && !activeFilter.equals(statusKey)) continue;

            String stateKey = statusKey + "|" + (long) auction.getCurrentHighestBid();

            // Lấy giá mới nhất
            double latestPrice = auction.getCurrentHighestBid();
            try {
                Response bResp = ServerClient.getInstance().send("GET_BIDS_BY_AUCTION", auction.getId());
                if (bResp.isSuccess()) {
                    List<com.auction.model.BidTransaction> bids =
                            (List<com.auction.model.BidTransaction>) bResp.getData();
                    if (!bids.isEmpty()) {
                        latestPrice = bids.stream()
                                .mapToDouble(com.auction.model.BidTransaction::getAmount)
                                .max().orElse(latestPrice);
                        auction.setCurrentHighestBid(latestPrice);
                    }
                }
            } catch (Exception ignored) {}

            stateKey = statusKey + "|" + (long) latestPrice;
            newState.put(auction.getId(), stateKey);
            newCache.put(auction.getId(), auction);

            String oldState = lastCardState.get(auction.getId());
            if (oldState == null) {
                newIds.add(auction.getId());
                structureChanged = true;
            } else if (!oldState.equals(stateKey)) {
                changedIds.add(auction.getId());
            }
        }

        // Card nào mất đi?
        for (String id : lastCardState.keySet()) {
            if (!newState.containsKey(id)) {
                structureChanged = true;
                break;
            }
        }

        if (!structureChanged && changedIds.isEmpty()) {
            // Không có gì thay đổi — chỉ update cache auction để countdown tick chính xác
            final Map<String, Auction> finalCache = newCache;
            Platform.runLater(() -> {
                auctionCache.clear();
                auctionCache.putAll(finalCache);
            });
            return;
        }

        // Lấy item/user — dùng cho cả rebuild hoàn toàn lẫn update từng card
        Response iResp = ServerClient.getInstance().send("GET_ALL_ITEMS");
        Response uResp = ServerClient.getInstance().send("GET_ALL_USERS");

        if (structureChanged) {
            // Rebuild hoàn toàn bằng data đã fetch — không gọi loadCards() lại
            List<Item> allItems = iResp.isSuccess() ? (List<Item>) iResp.getData() : List.of();
            List<User> allUsers = uResp.isSuccess() ? (List<User>) uResp.getData() : List.of();
            List<Auction> allAuctions = new ArrayList<>(newCache.values());

            String kwFinal = kw;
            final Map<String, String> finalStateR = newState;
            final Map<String, Auction> finalCacheR = newCache;

            List<VBox> cards = new ArrayList<>();
            for (Auction auction : allAuctions) {
                String statusKey = resolveStatusKeyLocal(auction);
                if (activeFilter != null && !activeFilter.equals(statusKey)) continue;
                Item item = allItems.stream().filter(i -> i.getId().equals(auction.getItemId())).findFirst().orElse(null);
                String itemName = item != null ? item.getName() : "";
                String cat = item != null ? item.getClass().getSimpleName() : "";
                if (!kwFinal.isEmpty() && !itemName.toLowerCase().contains(kwFinal) && !cat.toLowerCase().contains(kwFinal)) continue;
                VBox card = createCard(auction, item, allUsers, statusKey);
                cardMap.put(auction.getId(), card);
                cards.add(card);
            }

            final List<VBox> finalCards = cards;
            Platform.runLater(() -> {
                lastCardState.clear();
                lastCardState.putAll(finalStateR);
                auctionCache.clear();
                auctionCache.putAll(finalCacheR);
                auctionGrid.getChildren().clear();
                if (finalCards.isEmpty()) {
                    Label lbl = new Label("Không có phiên nào.");
                    lbl.setStyle("-fx-font-size: 15; -fx-text-fill: #888; -fx-padding: 60;");
                    auctionGrid.getChildren().add(lbl);
                } else {
                    auctionGrid.getChildren().addAll(finalCards);
                }
            });
            return;
        }

        // Chỉ cập nhật card bị thay đổi trạng thái/giá
        final Map<String, String> finalState = newState;
        final Map<String, Auction> finalCache = newCache;
        final List<String> finalChanged = changedIds;
        List<Item> items = iResp.isSuccess() ? (List<Item>) iResp.getData() : List.of();
        List<User> users = uResp.isSuccess() ? (List<User>) uResp.getData() : List.of();
        final List<Item> finalItems = items;
        final List<User> finalUsers = users;

        Platform.runLater(() -> {
            lastCardState.clear();
            lastCardState.putAll(finalState);
            auctionCache.clear();
            auctionCache.putAll(finalCache);

            for (String aId : finalChanged) {
                Auction auction = finalCache.get(aId);
                if (auction == null) continue;
                VBox oldCard = cardMap.get(aId);
                if (oldCard == null) continue;

                String statusKey = resolveStatusKeyLocal(auction);
                Item item = finalItems.stream()
                        .filter(i -> i.getId().equals(auction.getItemId()))
                        .findFirst().orElse(null);

                VBox newCard = createCard(auction, item, finalUsers, statusKey);
                cardMap.put(aId, newCard);

                // Thay card cũ bằng card mới trong grid
                int idx = auctionGrid.getChildren().indexOf(oldCard);
                if (idx >= 0) {
                    auctionGrid.getChildren().set(idx, newCard);
                }
            }
        });
    }

    /**
     * Quy đổi AuctionStatus → statusKey hiển thị.
     * - RUNNING mà endTime đã qua → tự FINISH phiên lên server → "FINISHED"
     * - OPEN mà startTime đã qua  → chuyển RUNNING lên server    → "RUNNING"
     * - OPEN mà startTime chưa đến                               → "UPCOMING"
     */
    private String resolveStatusKey(Auction auction) {
        switch (auction.getStatus()) {

            case RUNNING -> {
                if (auction.getEndTime() != null
                        && LocalDateTime.now().isAfter(auction.getEndTime())) {
                    autoFinishAuction(auction);
                    return "FINISHED";
                }
                return "RUNNING";
            }

            case OPEN -> {
                if (auction.getStartTime() != null
                        && LocalDateTime.now().isAfter(auction.getStartTime())) {
                    auction.setStatus(Auction.AuctionStatus.RUNNING);
                    ServerClient.getInstance().send("UPDATE_AUCTION_STATUS",
                            auction.getId(), Auction.AuctionStatus.RUNNING);
                    return "RUNNING";
                }
                return "UPCOMING";
            }

            case FINISHED, PAID -> { return "FINISHED"; }
            default              -> { return "FINISHED"; }
        }
    }

    @SuppressWarnings("unchecked")
    private void autoFinishAuction(Auction auction) {
        auction.setStatus(Auction.AuctionStatus.FINISHED);

        Response iResp = ServerClient.getInstance().send("GET_ALL_ITEMS");
        Response uResp = ServerClient.getInstance().send("GET_ALL_USERS");
        List<Item> allItems = iResp.isSuccess() ? (List<Item>) iResp.getData() : List.of();
        List<User> allUsers = uResp.isSuccess() ? (List<User>) uResp.getData() : List.of();

        Item auctionItem = allItems.stream()
                .filter(i -> i.getId().equals(auction.getItemId()))
                .findFirst().orElse(null);

        Seller auctionSeller = allUsers.stream()
                .filter(u -> u.getId().equals(auction.getSellerId()) && u instanceof Seller)
                .map(u -> (Seller) u)
                .findFirst().orElse(null);

        auction.finish(auctionItem, auctionSeller);

        ServerClient.getInstance().send("UPDATE_AUCTION", auction);
        if (auctionItem != null) {
            ServerClient.getInstance().send("UPDATE_ITEM", auctionItem);
        }
        String winnerId = auction.getCurrentLeaderId();
        if (winnerId != null) {
            ServerClient.getInstance().send("MARK_WON", auction.getId(), winnerId);
        }
    }

    // ── Build card ────────────────────────────────────────────────────────

    private VBox createCard(Auction auction, Item item, List<User> allUsers, String statusKey) {
        String category = (item != null) ? item.getClass().getSimpleName() : "Khác";
        String icon     = CATEGORY_ICONS.getOrDefault(category, "📦");
        String name     = (item != null) ? item.getName() : "Sản phẩm";
        double latestPrice = auction.getCurrentHighestBid();
        String price = String.format("%,.0f đ", latestPrice);
        String desc  = (item != null) ? item.getDescription() : "";

        String sellerName = allUsers.stream()
                .filter(u -> u.getId().equals(auction.getSellerId()))
                .map(User::getFullName).findFirst().orElse("Người bán");

        // Tính timer text ban đầu
        String timerText;
        switch (statusKey) {
            case "RUNNING" -> {
                if (auction.getEndTime() != null) {
                    long secs = java.time.Duration.between(LocalDateTime.now(), auction.getEndTime()).getSeconds();
                    timerText = secs > 0
                            ? String.format("%02d:%02d:%02d", secs / 3600, (secs % 3600) / 60, secs % 60)
                            : "00:00:00";
                } else {
                    timerText = "Đang diễn ra";
                }
            }
            case "UPCOMING" -> {
                if (auction.getStartTime() != null) {
                    long secs = java.time.Duration.between(LocalDateTime.now(), auction.getStartTime()).getSeconds();
                    timerText = secs > 0
                            ? String.format("%02d:%02d:%02d", secs / 3600, (secs % 3600) / 60, secs % 60)
                            : "00:00:00";
                } else {
                    timerText = "00:00:00";
                }
            }
            default -> timerText = "Đã kết thúc";
        }

        // --- Build card UI ---
        VBox card = new VBox(10);
        card.setPrefWidth(230);
        card.setPadding(new Insets(18));
        card.setAlignment(Pos.CENTER);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 14;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.10), 12, 0, 0, 4);" +
                "-fx-cursor: hand;");

        if (item != null && item.getImageData() != null && item.getImageData().length > 0) {
            try {
                ImageView iv = new ImageView(new Image(
                        new ByteArrayInputStream(item.getImageData()), 180, 120, true, true));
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
        timerLbl.setStyle("-fx-font-size: 11; -fx-text-fill: " +
                ("FINISHED".equals(statusKey) ? "#888;" : "#e53935;"));

        Label badge = new Label();
        switch (statusKey) {
            case "RUNNING"  -> { badge.setText("🟢 Đang diễn ra"); badge.setStyle("-fx-background-color: #e8f5e9; -fx-text-fill: #2e7d32; -fx-padding: 3 10; -fx-background-radius: 10; -fx-font-size: 11;"); }
            case "UPCOMING" -> { badge.setText("🔵 Sắp diễn ra");  badge.setStyle("-fx-background-color: #e3f2fd; -fx-text-fill: #1565c0; -fx-padding: 3 10; -fx-background-radius: 10; -fx-font-size: 11;"); }
            default         -> { badge.setText("⚫ Đã kết thúc");   badge.setStyle("-fx-background-color: #f5f5f5; -fx-text-fill: #666; -fx-padding: 3 10; -fx-background-radius: 10; -fx-font-size: 11;"); }
        }

        Button detailBtn = new Button("Xem chi tiết →");
        detailBtn.setPrefWidth(190);
        detailBtn.setStyle("-fx-background-color: #1a1a2e; -fx-text-fill: white;" +
                "-fx-background-radius: 8; -fx-padding: 9; -fx-cursor: hand; -fx-font-size: 12;");

        final Auction finalAuction = auction;

        detailBtn.setOnAction(event -> {
            if (refreshTimer != null) refreshTimer.stop();
            if (countdownTick != null) countdownTick.stop();
            new Thread(() -> {
                try {
                    Response bResp = ServerClient.getInstance().send("GET_BIDS_BY_AUCTION", finalAuction.getId());
                    if (bResp.isSuccess()) {
                        @SuppressWarnings("unchecked")
                        java.util.List<com.auction.model.BidTransaction> freshBids =
                                (java.util.List<com.auction.model.BidTransaction>) bResp.getData();
                        if (!freshBids.isEmpty()) {
                            double freshPrice = freshBids.stream()
                                    .mapToDouble(com.auction.model.BidTransaction::getAmount)
                                    .max().orElse(finalAuction.getCurrentHighestBid());
                            finalAuction.setCurrentHighestBid(freshPrice);
                            finalAuction.getBidHistory().clear();
                            finalAuction.getBidHistory().addAll(freshBids);
                        }
                    }
                } catch (Exception ignored) {}
                Platform.runLater(() -> {
                    try {
                        FXMLLoader loader = new FXMLLoader(getClass().getResource("/auctionsystem/auction-detail-view.fxml"));
                        Scene scene = new Scene(loader.load(), 1200, 750);
                        AuctionDetailController ctrl = loader.getController();
                        if (currentBidder != null) ctrl.setBidder(currentBidder);
                        if (!"BIDDER".equals(currentRole)) ctrl.setReadOnly(currentRole);
                        ctrl.setAuction(finalAuction);
                        Stage stage = (Stage) detailBtn.getScene().getWindow();
                        stage.setScene(scene); stage.show();
                    } catch (IOException e) { e.printStackTrace(); }
                });
            }, "open-detail").start();
        });

        // Đăng ký label vào map để countdown tick có thể update
        timerLabelMap.put(auction.getId(), timerLbl);
        priceLabelMap.put(auction.getId(), priceLbl);
        badgeLabelMap.put(auction.getId(), badge);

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
