package org.apache.maven.archetypes.hotelflow.Controller;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import org.apache.maven.archetypes.hotelflow.Model.Hotel;
import org.apache.maven.archetypes.hotelflow.Model.Role;
import org.apache.maven.archetypes.hotelflow.Model.User;
import org.apache.maven.archetypes.hotelflow.Util.DataStore;
import org.apache.maven.archetypes.hotelflow.Util.UserSession;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class HotelsController {

    @FXML private Label lblTotalHotels;
    @FXML private Label lblManagedHotels;
    @FXML private Label lblUnassignedHotels;
    @FXML private Label lblTotalHotelRooms;

    @FXML private TextField searchField;
    @FXML private Label statusMessageLabel;

    @FXML private TableView<Hotel> hotelsTable;
    @FXML private TableColumn<Hotel, Long> colHotelId;
    @FXML private TableColumn<Hotel, String> colHotelName;
    @FXML private TableColumn<Hotel, String> colAddress;
    @FXML private TableColumn<Hotel, String> colPhone;
    @FXML private TableColumn<Hotel, String> colEmail;
    @FXML private TableColumn<Hotel, String> colManager;
    @FXML private TableColumn<Hotel, String> colOwner;

    private final ObservableList<Hotel> masterHotels = DataStore.getInstance().getHotels();
    private FilteredList<Hotel> filteredHotels;

    @FXML
    public void initialize() {
        setupTable();
        setupFilters();
        updateKpisAndStatus();
    }

    private void setupTable() {
        colHotelId.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getHotelId()));
        colHotelName.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        colAddress.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getAddress()));
        colPhone.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getPhone()));
        colEmail.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getEmail()));

        colManager.setCellValueFactory(data -> {
            Long mId = data.getValue().getManagerId();
            if (mId == null) {
                return new SimpleStringProperty("UNASSIGNED");
            }
            User manager = DataStore.getInstance().findUserById(mId);
            return new SimpleStringProperty(manager != null ? manager.getFullName() + " (#" + mId + ")" : "Manager #" + mId);
        });

        colManager.setCellFactory(col -> new TableCell<Hotel, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if ("UNASSIGNED".equals(item)) {
                        setStyle("-fx-text-fill: #d97706; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                    }
                }
            }
        });

        colOwner.setCellValueFactory(data -> {
            Long oId = data.getValue().getOwnerId();
            if (oId == null) return new SimpleStringProperty("-");
            User owner = DataStore.getInstance().findUserById(oId);
            return new SimpleStringProperty(owner != null ? owner.getFullName() : "Owner #" + oId);
        });

        filteredHotels = new FilteredList<>(masterHotels, this::isHotelAccessibleToCurrentUser);
        hotelsTable.setItems(filteredHotels);
    }

    private boolean isHotelAccessibleToCurrentUser(Hotel h) {
        if (h == null) return false;
        User current = UserSession.getInstance().getCurrentUser();
        if (current == null || current.getRole() == Role.ADMINISTRATOR) {
            return true;
        }
        if (current.getRole() == Role.OWNER) {
            return h.getOwnerId() != null && h.getOwnerId().equals(current.getUserId());
        }
        if (current.getRole() == Role.MANAGER || current.getRole() == Role.RECEPTIONIST) {
            return current.getHotelId() != null && current.getHotelId().equals(h.getHotelId());
        }
        return false;
    }

    private void setupFilters() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applySearchFilter());
        applySearchFilter();
    }

    private void applySearchFilter() {
        String q = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
        filteredHotels.setPredicate(h -> {
            if (!isHotelAccessibleToCurrentUser(h)) return false;
            if (q.isEmpty()) return true;
            return (h.getName() != null && h.getName().toLowerCase().contains(q))
                    || (h.getAddress() != null && h.getAddress().toLowerCase().contains(q))
                    || (h.getEmail() != null && h.getEmail().toLowerCase().contains(q))
                    || String.valueOf(h.getHotelId()).contains(q);
        });
        hotelsTable.refresh();
        updateKpisAndStatus();
    }

    private void updateKpisAndStatus() {
        List<Hotel> scopedHotels = masterHotels.stream()
                .filter(this::isHotelAccessibleToCurrentUser)
                .collect(Collectors.toList());

        int total = scopedHotels.size();
        long managed = scopedHotels.stream().filter(h -> h.getManagerId() != null).count();
        long unassigned = total - managed;

        java.util.Set<Long> scopedIds = scopedHotels.stream()
                .map(Hotel::getHotelId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        long roomsCount = DataStore.getInstance().getRooms().stream()
                .filter(r -> r.getHotelId() != null && scopedIds.contains(r.getHotelId()))
                .count();

        if (lblTotalHotels != null) lblTotalHotels.setText(String.valueOf(total));
        if (lblManagedHotels != null) lblManagedHotels.setText(String.valueOf(managed));
        if (lblUnassignedHotels != null) lblUnassignedHotels.setText(String.valueOf(unassigned));
        if (lblTotalHotelRooms != null) lblTotalHotelRooms.setText(String.valueOf(roomsCount));

        if (statusMessageLabel != null) {
            statusMessageLabel.setText("Showing " + filteredHotels.size() + " of your hotel properties.");
        }
    }

    private List<User> getManagersForCurrentOwner() {
        User current = UserSession.getInstance().getCurrentUser();
        return DataStore.getInstance().getUsers().stream()
                .filter(u -> u.getRole() == Role.MANAGER)
                .filter(u -> {
                    if (current == null || current.getRole() == Role.ADMINISTRATOR) {
                        return true;
                    }
                    if (current.getRole() == Role.OWNER) {
                        if (u.getCreatedByUserId() != null) {
                            return u.getCreatedByUserId().equals(current.getUserId());
                        }
                        if (u.getHotelId() != null) {
                            Hotel h = DataStore.getInstance().findHotelById(u.getHotelId());
                            return h != null && h.getOwnerId() != null && h.getOwnerId().equals(current.getUserId());
                        }
                        return false;
                    }
                    return false;
                })
                .collect(Collectors.toList());
    }

    private Optional<User> showQuickCreateManagerDialog() {
        Dialog<User> mgrDialog = new Dialog<>();
        mgrDialog.setTitle("Create New Manager Account (FR-05)");
        mgrDialog.setHeaderText("Owner Portal: Create a new General Manager for your hotels");

        ButtonType createBtn = new ButtonType("Create Manager", ButtonBar.ButtonData.OK_DONE);
        mgrDialog.getDialogPane().getButtonTypes().addAll(createBtn, ButtonType.CANCEL);

        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(12);
        g.setPadding(new Insets(20, 20, 10, 10));

        TextField usernameField = new TextField();
        usernameField.setPromptText("e.g. ahmet.manager");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password (e.g. 123)");
        TextField fullNameField = new TextField();
        fullNameField.setPromptText("e.g. Ahmet Yilmaz");
        TextField emailField = new TextField();
        emailField.setPromptText("e.g. ahmet@hotel.com");

        g.add(new Label("Username *:"), 0, 0);
        g.add(usernameField, 1, 0);
        g.add(new Label("Password *:"), 0, 1);
        g.add(passwordField, 1, 1);
        g.add(new Label("Full Name *:"), 0, 2);
        g.add(fullNameField, 1, 2);
        g.add(new Label("Email *:"), 0, 3);
        g.add(emailField, 1, 3);

        mgrDialog.getDialogPane().setContent(g);

        mgrDialog.setResultConverter(btn -> {
            if (btn == createBtn) {
                String uName = usernameField.getText() != null ? usernameField.getText().trim() : "";
                String pwd = passwordField.getText() != null ? passwordField.getText().trim() : "";
                String fName = fullNameField.getText() != null ? fullNameField.getText().trim() : "";
                String email = emailField.getText() != null ? emailField.getText().trim() : "";

                if (uName.isEmpty() || pwd.isEmpty() || fName.isEmpty() || email.isEmpty()) {
                    showAlert(Alert.AlertType.ERROR, "Missing Fields", "Please complete all required fields.");
                    return null;
                }
                if (DataStore.getInstance().findUserByUsername(uName) != null) {
                    showAlert(Alert.AlertType.ERROR, "Duplicate Username", "Username '" + uName + "' is already taken.");
                    return null;
                }

                User current = UserSession.getInstance().getCurrentUser();
                String hashed = org.apache.maven.archetypes.hotelflow.Util.PasswordUtil.hashPassword(pwd);
                User newMgr = new User(null, uName, hashed, fName, email, Role.MANAGER, null);
                if (current != null && current.getUserId() != null) {
                    newMgr.setCreatedByUserId(current.getUserId());
                }
                DataStore.getInstance().addUser(newMgr);
                return newMgr;
            }
            return null;
        });

        return mgrDialog.showAndWait();
    }

    @FXML
    private void handleNewHotel() {
        Dialog<Hotel> dialog = new Dialog<>();
        dialog.setTitle("Register New Hotel Property");
        dialog.setHeaderText("Owner Portal: Create and register a new hotel in the system (FR-04)");

        ButtonType saveBtn = new ButtonType("Add Hotel", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20, 20, 10, 10));

        TextField nameField = new TextField();
        nameField.setPromptText("e.g. Royal Palace Varna Resort");

        TextField addressField = new TextField();
        addressField.setPromptText("e.g. 5 Sea Garden Lane, Varna");

        TextField phoneField = new TextField();
        phoneField.setPromptText("e.g. +359 52 789123");

        TextField emailField = new TextField();
        emailField.setPromptText("e.g. royal@varna-hotels.bg");

        List<User> availableManagers = getManagersForCurrentOwner();

        ComboBox<User> managerCombo = new ComboBox<>();
        managerCombo.getItems().addAll(availableManagers);
        managerCombo.setPromptText(availableManagers.isEmpty() ? "No managers yet — click + New Manager" : "Optional: Assign initial manager");

        Button btnNewMgr = new Button("+ New Manager");
        btnNewMgr.setStyle("-fx-background-color: #059669; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 5; -fx-cursor: hand;");
        btnNewMgr.setOnAction(e -> showQuickCreateManagerDialog().ifPresent(created -> {
            managerCombo.getItems().add(created);
            managerCombo.setValue(created);
        }));

        javafx.scene.layout.HBox managerRow = new javafx.scene.layout.HBox(8, managerCombo, btnNewMgr);

        grid.add(new Label("Hotel Name *:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Address *:"), 0, 1);
        grid.add(addressField, 1, 1);
        grid.add(new Label("Phone *:"), 0, 2);
        grid.add(phoneField, 1, 2);
        grid.add(new Label("Email *:"), 0, 3);
        grid.add(emailField, 1, 3);
        grid.add(new Label("Assign Manager:"), 0, 4);
        grid.add(managerRow, 1, 4);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == saveBtn) {
                String name = nameField.getText() != null ? nameField.getText().trim() : "";
                String address = addressField.getText() != null ? addressField.getText().trim() : "";
                String phone = phoneField.getText() != null ? phoneField.getText().trim() : "";
                String email = emailField.getText() != null ? emailField.getText().trim() : "";

                if (name.isEmpty() || address.isEmpty() || phone.isEmpty() || email.isEmpty()) {
                    showAlert(Alert.AlertType.ERROR, "Missing Information", "Please complete all required fields.");
                    return null;
                }

                User current = UserSession.getInstance().getCurrentUser();
                Long ownerId = (current != null && current.getRole() == Role.OWNER) ? current.getUserId() : 2L;

                Long managerId = managerCombo.getValue() != null ? managerCombo.getValue().getUserId() : null;

                return new Hotel(null, ownerId, managerId, name, address, phone, email);
            }
            return null;
        });

        Optional<Hotel> result = dialog.showAndWait();
        result.ifPresent(hotel -> {
            DataStore.getInstance().addHotel(hotel);
            applySearchFilter();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Hotel '" + hotel.getName() + "' created successfully!");
        });
    }

    @FXML
    private void handleAssignManager() {
        Hotel selected = hotelsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a hotel from the table first.");
            return;
        }

        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Assign Hotel Manager (FR-05)");
        dialog.setHeaderText("Assign a designated General Manager for: " + selected.getName());

        ButtonType assignBtn = new ButtonType("Save Assignment", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(assignBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20, 20, 10, 10));

        List<User> managers = getManagersForCurrentOwner();

        ComboBox<User> managerCombo = new ComboBox<>();
        managerCombo.getItems().addAll(managers);
        managerCombo.setPromptText(managers.isEmpty() ? "Click + New Manager to create one" : "Select your manager");

        if (selected.getManagerId() != null) {
            User currentMgr = DataStore.getInstance().findUserById(selected.getManagerId());
            if (currentMgr != null && managers.contains(currentMgr)) {
                managerCombo.setValue(currentMgr);
            }
        } else if (!managers.isEmpty()) {
            managerCombo.setValue(managers.get(0));
        }

        Button btnNewMgr = new Button("+ New Manager");
        btnNewMgr.setStyle("-fx-background-color: #059669; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 5; -fx-cursor: hand;");
        btnNewMgr.setOnAction(e -> showQuickCreateManagerDialog().ifPresent(created -> {
            managerCombo.getItems().add(created);
            managerCombo.setValue(created);
        }));

        javafx.scene.layout.HBox managerRow = new javafx.scene.layout.HBox(8, managerCombo, btnNewMgr);

        grid.add(new Label("Hotel:"), 0, 0);
        grid.add(new Label(selected.getName() + " (#" + selected.getHotelId() + ")"), 1, 0);
        grid.add(new Label("Select Manager *:"), 0, 1);
        grid.add(managerRow, 1, 1);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == assignBtn) {
                User chosen = managerCombo.getValue();
                if (chosen == null) {
                    showAlert(Alert.AlertType.ERROR, "Selection Required", "Please select a manager.");
                    return false;
                }

                return DataStore.getInstance().assignManagerToHotel(selected.getHotelId(), chosen.getUserId());
            }
            return false;
        });

        Optional<Boolean> result = dialog.showAndWait();
        result.ifPresent(ok -> {
            if (ok) {
                hotelsTable.refresh();
                updateKpisAndStatus();
                showAlert(Alert.AlertType.INFORMATION, "Manager Assigned",
                        "Manager successfully assigned to " + selected.getName() + "!");
            }
        });
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        hotelsTable.refresh();
        updateKpisAndStatus();
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
