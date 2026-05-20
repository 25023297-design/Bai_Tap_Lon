package com.auction.auctionsystem;

import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;
import com.auction.pattern.AuctionManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.io.IOException;

public class LoginController {

    static final int APP_WIDTH   = 1200;
    static final int APP_HEIGHT  = 750;
    static final int AUTH_WIDTH  = 900;
    static final int AUTH_HEIGHT = 600;

    @FXML private TextField    emailField;
    @FXML private PasswordField passwordField;
    @FXML private Button       loginButton;
    @FXML private Label        errorLabel;
    @FXML private Label        registerLink;

    @FXML
    public void initialize() {
        registerLink.setOnMouseClicked(event -> {
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/register-view.fxml"));
                Scene scene = new Scene(loader.load(), AUTH_WIDTH, AUTH_HEIGHT);
                Stage stage = (Stage) emailField.getScene().getWindow();
                stage.setScene(scene);
                stage.show();
            } catch (IOException e) { e.printStackTrace(); }
        });
    }

    @FXML
    private void handleLogin() {
        String email    = emailField.getText().trim();
        String password = passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Vui lòng nhập đầy đủ thông tin!");
            return;
        }

        // FIX: Kiểm tra ban qua AuctionManager TRƯỚC — isActive=false chặn đăng nhập
        for (User u : AuctionManager.getInstance().getUsers()) {
            if (u.getEmail().equals(email) && !u.isActive()) {
                errorLabel.setText("Tài khoản đã bị khóa. Liên hệ Admin!");
                return;
            }
        }

        // Tìm trong RegisterController.userList (hệ thống đăng ký JSON)
        String[] found = null;
        for (String[] user : RegisterController.userList) {
            if (user[1].equals(email) && user[2].equals(password)) { found = user; break; }
        }

        // Tài khoản demo mặc định
        if (found == null) {
            if      (email.equals("admin@demo.com")  && password.equals("admin123"))
                found = new String[]{"Admin Demo",  email, password, "Admin"};
            else if (email.equals("seller@demo.com") && password.equals("seller123"))
                found = new String[]{"Seller Demo", email, password, "Seller"};
            else if (email.equals("bidder@demo.com") && password.equals("bidder123"))
                found = new String[]{"Bidder Demo", email, password, "Bidder"};
        }

        if (found == null) { errorLabel.setText("Email hoặc mật khẩu không đúng!"); return; }

        String role = found[3];
        String name = found[0];

        try {
            Stage stage = (Stage) emailField.getScene().getWindow();

            if ("Admin".equals(role)) {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/admin-view.fxml"));
                stage.setScene(new Scene(loader.load(), APP_WIDTH, APP_HEIGHT));

            } else if ("Seller".equals(role)) {
                Seller seller = findOrCreateSeller(email, password, name);
                // FIX: kiểm tra lại isActive của object trong AuctionManager
                if (!seller.isActive()) {
                    errorLabel.setText("Tài khoản đã bị khóa. Liên hệ Admin!");
                    return;
                }
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/seller-view.fxml"));
                Scene scene = new Scene(loader.load(), APP_WIDTH, APP_HEIGHT);
                SellerController ctrl = loader.getController();
                ctrl.setSeller(seller);
                stage.setScene(scene);

            } else {
                Bidder bidder = findOrCreateBidder(email, password, name);
                // FIX: kiểm tra lại isActive của object trong AuctionManager
                if (!bidder.isActive()) {
                    errorLabel.setText("Tài khoản đã bị khóa. Liên hệ Admin!");
                    return;
                }
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/bidder-dashboard-view.fxml"));
                Scene scene = new Scene(loader.load(), APP_WIDTH, APP_HEIGHT);
                BidderDashboardController ctrl = loader.getController();
                ctrl.setBidder(bidder);
                stage.setScene(scene);
            }
            stage.show();
        } catch (IOException e) {
            errorLabel.setText("Lỗi hệ thống!");
            e.printStackTrace();
        }
    }

    private Seller findOrCreateSeller(String email, String password, String name) {
        for (var u : AuctionManager.getInstance().getUsers()) {
            if (u instanceof Seller && u.getEmail().equals(email)) return (Seller) u;
        }
        Seller seller = new Seller(email, password, email, name);
        AuctionManager.getInstance().addUser(seller);
        return seller;
    }

    private Bidder findOrCreateBidder(String email, String password, String name) {
        for (var u : AuctionManager.getInstance().getUsers()) {
            if (u instanceof Bidder && u.getEmail().equals(email)) return (Bidder) u;
        }
        Bidder bidder = new Bidder(email, password, email, name, 50_000_000);
        AuctionManager.getInstance().addUser(bidder);
        return bidder;
    }
}