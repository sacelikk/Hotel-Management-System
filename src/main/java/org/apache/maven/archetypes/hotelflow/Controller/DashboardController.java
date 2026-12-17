package org.apache.maven.archetypes.hotelflow.Controller;

import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import org.apache.maven.archetypes.hotelflow.HelloApplication;
import org.apache.maven.archetypes.hotelflow.Model.Notification;
import org.apache.maven.archetypes.hotelflow.Model.Role;
import org.apache.maven.archetypes.hotelflow.Model.User;
import org.apache.maven.archetypes.hotelflow.Util.DataStore;
import org.apache.maven.archetypes.hotelflow.Util.UserSession;

import java.io.IOException;
import java.util.List;

public class DashboardController {

    @FXML private Label userNameLabel;
    @FXML private Label userRoleBadge;
    @FXML private Label welcomeHeaderLabel;
    @FXML private StackPane contentArea;

    // Menü Butonları
    @FXML private Button btnManageOwners;
    @FXML private Button btnHotels;
    @FXML private Button btnAssignManagers;
    @FXML private Button btnReceptionists;
    @FXML private Button btnServices;
    @FXML private Button btnRooms;
    @FXML private Button btnReservations;
    @FXML private Button btnCheckIn;
    @FXML private Button btnClients;
    @FXML private Button btnReports;
    @FXML private Button btnNotifications;

    @FXML
    public void initialize() {
        User currentUser = UserSession.getInstance().getCurrentUser();
        if (currentUser == null) {
            return;
        }

        userNameLabel.setText(currentUser.getFullName());
        userRoleBadge.setText(currentUser.getRole().name());
        welcomeHeaderLabel.setText("Welcome back, " + currentUser.getFullName() + "!");

        // Rol yetkilerine göre butonları filtrele (FR-02)
        applyRolePermissions(currentUser.getRole());

        // Buton tıklama eylemlerini bağla
        setupNavigationActions(currentUser.getRole());

        // Bildirimleri tazele ve rozet sayacını güncelle (FR-22)
        DataStore.getInstance().refreshExpiringNotifications();
        updateNotificationBadge();
        DataStore.getInstance().getNotifications().addListener((ListChangeListener<Notification>) change ->
                Platform.runLater(this::updateNotificationBadge));
    }

    private void setupNavigationActions(Role role) {
        if (btnManageOwners != null) {
            btnManageOwners.setOnAction(e -> loadUsersView(Role.OWNER));
        }

        if (btnReceptionists != null) {
            btnReceptionists.setOnAction(e -> loadUsersView(Role.RECEPTIONIST));
        }

        if (btnHotels != null) {
            btnHotels.setOnAction(e -> loadView("hotels-view.fxml"));
        }

        if (btnAssignManagers != null) {
            btnAssignManagers.setOnAction(e -> loadUsersView(Role.MANAGER));
        }

        if (btnRooms != null) {
            btnRooms.setOnAction(e -> loadView("rooms-view.fxml"));
        }

        if (btnReservations != null) {
            btnReservations.setOnAction(e -> loadView("reservations-view.fxml"));
        }

        if (btnCheckIn != null) {
            btnCheckIn.setOnAction(e -> loadView("checkin-view.fxml"));
        }

        if (btnClients != null) {
            btnClients.setOnAction(e -> loadView("clients-view.fxml"));
        }

        if (btnServices != null) {
            btnServices.setOnAction(e -> loadView("services-view.fxml"));
        }

        // Rol bazlı ilk karşılama görünümü
        if (role == Role.ADMINISTRATOR) {
            loadUsersView(Role.OWNER);
        } else if (role == Role.OWNER) {
            loadView("hotels-view.fxml");
        } else {
            loadView("rooms-view.fxml");
        }
    }

    public void loadUsersView(Role targetRole) {
        try {
            FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("users-management-view.fxml"));
            Node node = loader.load();
            UsersManagementController controller = loader.getController();
            if (controller != null && targetRole != null) {
                controller.setRoleFilter(targetRole);
            }
            contentArea.getChildren().setAll(node);
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Görünüm yüklenemedi: users-management-view.fxml");
        }
    }

    @FXML
    private void handleReportsClick() {
        loadView("reports-view.fxml");
    }

    public void loadView(String fxmlFile) {
        try {
            FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource(fxmlFile));
            Node node = loader.load();
            contentArea.getChildren().setAll(node);
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Görünüm yüklenemedi: " + fxmlFile);
        }
    }

    private void applyRolePermissions(Role role) {
        hideAllMenuButtons();

        switch (role) {
            case ADMINISTRATOR:
                // FR-03 & 4.1: Administrator manages Owner accounts and administrative reporting only
                setButtonVisible(btnManageOwners, true);
                setButtonVisible(btnReports, true);
                break;
            case OWNER:
                setButtonVisible(btnHotels, true);
                setButtonVisible(btnAssignManagers, true);
                setButtonVisible(btnRooms, true);
                setButtonVisible(btnServices, true);
                setButtonVisible(btnReports, true);
                break;
            case MANAGER:
                setButtonVisible(btnRooms, true);
                setButtonVisible(btnReceptionists, true);
                setButtonVisible(btnServices, true);
                setButtonVisible(btnReports, true);
                break;
            case RECEPTIONIST:
                setButtonVisible(btnRooms, true);
                setButtonVisible(btnReservations, true);
                setButtonVisible(btnCheckIn, true);
                setButtonVisible(btnClients, true);
                setButtonVisible(btnServices, true);
                setButtonVisible(btnReports, true);
                break;
        }
    }

    private void hideAllMenuButtons() {
        setButtonVisible(btnManageOwners, false);
        setButtonVisible(btnHotels, false);
        setButtonVisible(btnAssignManagers, false);
        setButtonVisible(btnReceptionists, false);
        setButtonVisible(btnServices, false);
        setButtonVisible(btnRooms, false);
        setButtonVisible(btnReservations, false);
        setButtonVisible(btnCheckIn, false);
        setButtonVisible(btnClients, false);
        setButtonVisible(btnReports, false);
    }

    private void setButtonVisible(Button btn, boolean visible) {
        if (btn != null) {
            btn.setVisible(visible);
            btn.setManaged(visible);
        }
    }

    private void updateNotificationBadge() {
        if (btnNotifications != null) {
            User currentUser = UserSession.getInstance().getCurrentUser();
            long unread = DataStore.getInstance().getNotificationsForUser(currentUser).stream().filter(n -> !n.isRead()).count();
            if (unread > 0) {
                btnNotifications.setText("🔔 Alerts & Checkout Due (" + unread + ")");
                btnNotifications.setStyle("-fx-background-color: #fef2f2; -fx-text-fill: #dc2626; -fx-font-weight: bold; -fx-border-color: #fecaca; -fx-border-radius: 20; -fx-background-radius: 20; -fx-padding: 8 16; -fx-cursor: hand;");
            } else {
                btnNotifications.setText("🔔 Notifications (0)");
                btnNotifications.setStyle("-fx-background-color: #f8fafc; -fx-text-fill: #64748b; -fx-font-weight: normal; -fx-border-color: #e2e8f0; -fx-border-radius: 20; -fx-background-radius: 20; -fx-padding: 8 16; -fx-cursor: hand;");
            }
        }
    }

    @FXML
    private void handleShowNotifications() {
        DataStore.getInstance().refreshExpiringNotifications();
        User currentUser = UserSession.getInstance().getCurrentUser();
        List<Notification> notifs = DataStore.getInstance().getNotificationsForUser(currentUser);

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Expiring Stays & Operational Alerts (FR-22)");
        dialog.setHeaderText("Front Desk Notifications: Checkout due and operational reminders");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox box = new VBox(10);
        box.setPadding(new Insets(16));
        box.setPrefWidth(550);

        if (notifs.isEmpty()) {
            box.getChildren().add(new Label("No active alerts or expiring reservations at this moment."));
        } else {
            for (Notification n : notifs) {
                HBox item = new HBox(8);
                item.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                item.setStyle("-fx-background-color: " + (n.isRead() ? "#f8fafc" : "#fff1f2") + "; -fx-padding: 10 14; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-radius: 8;");

                VBox textFlow = new VBox(2);
                Label msg = new Label(n.getMessage());
                msg.setStyle("-fx-font-weight: bold; -fx-text-fill: " + (n.isRead() ? "#475569" : "#b91c1c") + ";");
                Label date = new Label("Logged: " + n.getCreatedAt().toString().replace('T', ' '));
                date.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
                textFlow.getChildren().addAll(msg, date);
                HBox.setHgrow(textFlow, Priority.ALWAYS);

                Button markRead = new Button(n.isRead() ? "Read" : "Mark Read");
                markRead.setStyle("-fx-background-color: #f1f5f9; -fx-font-size: 11px; -fx-cursor: hand;");
                markRead.setOnAction(e -> {
                    DataStore.getInstance().markNotificationAsRead(n);
                    updateNotificationBadge();
                    item.setStyle("-fx-background-color: #f8fafc; -fx-padding: 10 14; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-radius: 8;");
                    msg.setStyle("-fx-font-weight: bold; -fx-text-fill: #475569;");
                    markRead.setText("Read");
                });

                item.getChildren().addAll(textFlow, markRead);
                box.getChildren().add(item);
            }
        }

        ScrollPane sp = new ScrollPane(box);
        sp.setFitToWidth(true);
        sp.setPrefHeight(350);
        dialog.getDialogPane().setContent(sp);
        dialog.showAndWait();
        updateNotificationBadge();
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        UserSession.getInstance().logout();

        try {
            FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
            Scene scene = new Scene(fxmlLoader.load(), 1100, 700);
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setTitle("HotelFlow - Login");
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
