package com.auction.auctionsystem;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import com.auction.storage.UserStorage;

public class RegisterController {

    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private ComboBox<String> roleComboBox;
    @FXML private Label errorLabel;
    @FXML private Label loginLink;

    public static List<String[]> userList = UserStorage.loadUsers();

    @FXML
    public void initialize() {
        roleComboBox.getItems().addAll("Admin", "Bidder", "Seller");
        roleComboBox.setValue("Bidder");

        loginLink.setOnMouseClicked(event -> chuyenSangDangNhap());
    }

    @FXML
    private void handleRegister() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String confirm = confirmPasswordField.getText();
        String role = roleComboBox.getValue();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Vui long nhap day du thong tin!");
            return;
        }
        if (!email.contains("@")) {
            errorLabel.setText("Email khong hop le!");
            return;
        }
        if (!password.equals(confirm)) {
            errorLabel.setText("Mat khau khong khop!");
            return;
        }
        if (password.length() < 6) {
            errorLabel.setText("Mat khau phai co it nhat 6 ky tu!");
            return;
        }
        for (String[] user : userList) {
            if (user[1].equals(email)) {
                errorLabel.setText("Email nay da duoc dang ky!");
                return;
            }
        }

        userList.add(new String[]{name, email, password, role});
        UserStorage.saveUsers(userList);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Thanh cong");
        alert.setHeaderText(null);
        alert.setContentText("Dang ky thanh cong! Vai tro: " + role + ". Vui long dang nhap.");
        alert.showAndWait();

        chuyenSangDangNhap();
    }

    private void chuyenSangDangNhap() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/auctionsystem/login-view.fxml")
            );
            Scene scene = new Scene(loader.load(), 900, 600);
            Stage stage = (Stage) emailField.getScene().getWindow();
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            errorLabel.setText("Loi chuyen man hinh!");
            e.printStackTrace();
        }
    }
}
