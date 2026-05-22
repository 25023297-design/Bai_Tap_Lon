package com.auction.auctionsystem;

import com.auction.client.ServerClient;
import com.auction.model.user.Admin;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;
import com.auction.server.Response;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.io.IOException;

public class RegisterController {

    @FXML private TextField        nameField;
    @FXML private TextField        emailField;
    @FXML private PasswordField    passwordField;
    @FXML private PasswordField    confirmPasswordField;
    @FXML private ComboBox<String> roleComboBox;
    @FXML private Label            errorLabel;
    @FXML private Label            loginLink;

    @FXML
    public void initialize() {
        roleComboBox.getItems().addAll("Bidder", "Seller");
        roleComboBox.setValue("Bidder");
        loginLink.setOnMouseClicked(event -> chuyenSangDangNhap());
    }

    @FXML
    private void handleRegister() {
        String name     = nameField.getText().trim();
        String email    = emailField.getText().trim();
        String password = passwordField.getText();
        String confirm  = confirmPasswordField.getText();
        String role     = roleComboBox.getValue();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Vui lòng nhập đầy đủ thông tin!"); return;
        }
        if (!email.contains("@")) {
            errorLabel.setText("Email không hợp lệ!"); return;
        }
        if (!password.equals(confirm)) {
            errorLabel.setText("Mật khẩu không khớp!"); return;
        }
        if (password.length() < 6) {
            errorLabel.setText("Mật khẩu phải có ít nhất 6 ký tự!"); return;
        }

        // Kiểm tra email qua server
        Response existResp = ServerClient.getInstance().send("EMAIL_EXISTS", email);
        if (existResp.isSuccess() && Boolean.TRUE.equals(existResp.getData())) {
            errorLabel.setText("Email này đã được đăng ký!"); return;
        }

        User user = switch (role) {
            case "Seller" -> new Seller(name, password, email, name);
            case "Admin"  -> new Admin(name, password, email, name);
            default       -> new Bidder(name, password, email, name, 50_000_000);
        };

        // Gửi REGISTER qua socket → Server
        Response resp = ServerClient.getInstance().send("REGISTER", user);
        if (!resp.isSuccess()) {
            errorLabel.setText(resp.getMessage()); return;
        }

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Thành công");
        alert.setHeaderText(null);
        alert.setContentText("Đăng ký thành công! Vai trò: " + role + ". Vui lòng đăng nhập.");
        alert.showAndWait();

        chuyenSangDangNhap();
    }

    private void chuyenSangDangNhap() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/auctionsystem/login-view.fxml"));
            Stage stage = (Stage) emailField.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 900, 600));
            stage.show();
        } catch (IOException e) {
            errorLabel.setText("Lỗi chuyển màn hình!");
            e.printStackTrace();
        }
    }
}
