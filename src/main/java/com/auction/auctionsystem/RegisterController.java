package com.auction.auctionsystem;

import com.auction.dao.UserDAO;
import com.auction.model.user.Admin;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.io.IOException;

public class RegisterController {

    @FXML private TextField     nameField;
    @FXML private TextField     emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private ComboBox<String> roleComboBox;
    @FXML private Label         errorLabel;
    @FXML private Label         loginLink;

    private final UserDAO userDAO = new UserDAO();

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

        // Validate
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

        // Kiểm tra email đã tồn tại (query MySQL)
        if (userDAO.emailExists(email)) {
            errorLabel.setText("Email này đã được đăng ký!"); return;
        }

        // Tạo User object theo role
        User user = switch (role) {
            case "Seller" -> new Seller(name, password, email, name);
            case "Admin"  -> new Admin(name, password, email, name);
            default       -> new Bidder(name, password, email, name, 50_000_000);
        };

        // Insert vào MySQL
        boolean ok = userDAO.insert(user);
        if (!ok) {
            errorLabel.setText("Đăng ký thất bại! Thử lại."); return;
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
