package org.apache.maven.archetypes.hotelflow.Controller;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import org.apache.maven.archetypes.hotelflow.Model.*;
import org.apache.maven.archetypes.hotelflow.Util.DataStore;

import java.time.LocalDate;
import java.util.Optional;

public class RoomsController {

    @FXML private Label lblTotalRooms;
    @FXML private Label lblAvailableRooms;
    @FXML private Label lblOccupiedRooms;
    @FXML private Label lblMaintenanceRooms;

    @FXML private TextField searchField;
    @FXML private ComboBox<Hotel> hotelFilterCombo;
    @FXML private ComboBox<String> floorFilterCombo;
    @FXML private ComboBox<String> categoryFilterCombo;
    @FXML private ComboBox<String> statusFilterCombo;

    @FXML private TableView<Room> roomsTable;
    @FXML private TableColumn<Room, String> colHotel;
    @FXML private TableColumn<Room, String> colRoomNumber;
    @FXML private TableColumn<Room, String> colFloor;
    @FXML private TableColumn<Room, String> colCategory;
    @FXML private TableColumn<Room, String> colCapacity;
    @FXML private TableColumn<Room, String> colPrice;
    @FXML private TableColumn<Room, RoomStatus> colStatus;
    @FXML private TableColumn<Room, String> colCurrentGuest;

    @FXML private Button btnManageRates;
    @FXML private Button btnAddNewRoom;

    @FXML private Label statusMessageLabel;

    private final ObservableList<Room> masterRooms = DataStore.getInstance().getRooms();
    private FilteredList<Room> filteredRooms;

    @FXML
    public void initialize() {
        DataStore.getInstance().syncRoomStatuses();
        applyRoleRestrictions();
        setupColumns();
        loadRoomsData();
        setupFilters();
        updateKpiCounts();
    }

    private void applyRoleRestrictions() {
        User current = org.apache.maven.archetypes.hotelflow.Util.UserSession.getInstance().getCurrentUser();
        boolean canManageInventory = current == null
                || current.getRole() == Role.OWNER
                || current.getRole() == Role.MANAGER;
        if (btnManageRates != null) {
            btnManageRates.setVisible(canManageInventory);
            btnManageRates.setManaged(canManageInventory);
        }
        if (btnAddNewRoom != null) {
            btnAddNewRoom.setVisible(canManageInventory);
            btnAddNewRoom.setManaged(canManageInventory);
        }
    }

    private void setupColumns() {
        if (colHotel != null) {
            colHotel.setCellValueFactory(data -> {
                Long hId = data.getValue().getHotelId();
                Hotel h = hId != null ? DataStore.getInstance().findHotelById(hId) : null;
                return new SimpleStringProperty(h != null ? h.getName() : (hId != null ? "Hotel #" + hId : "-"));
            });
        }

        colRoomNumber.setCellValueFactory(data ->
                new SimpleStringProperty("Room #" + (data.getValue().getRoomNumber() != null ? data.getValue().getRoomNumber() : data.getValue().getRoomId())));

        colFloor.setCellValueFactory(data ->
                new SimpleStringProperty("Floor " + data.getValue().getFloor()));

        colCategory.setCellValueFactory(data -> {
            RoomCategory cat = data.getValue().getRoomCategory();
            return new SimpleStringProperty(cat != null ? cat.getName() : "Standard");
        });

        colCapacity.setCellValueFactory(data -> {
            RoomCategory cat = data.getValue().getRoomCategory();
            int cap = cat != null ? cat.getCapacity() : 2;
            return new SimpleStringProperty(cap + " Guests");
        });

        colPrice.setCellValueFactory(data -> {
            RoomCategory cat = data.getValue().getRoomCategory();
            double price = cat != null ? cat.getBasePrice() : 85.0;
            return new SimpleStringProperty(String.format("€%.2f / night", price));
        });

        colStatus.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getRoomStatus()));

        colStatus.setCellFactory(col -> new TableCell<Room, RoomStatus>() {
            @Override
            protected void updateItem(RoomStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.name());
                    switch (item) {
                        case AVAILABLE:
                            setStyle("-fx-text-fill: #15803d; -fx-font-weight: bold;");
                            break;
                        case OCCUPIED:
                            setStyle("-fx-text-fill: #b91c1c; -fx-font-weight: bold;");
                            break;
                        case MAINTENANCE:
                            setStyle("-fx-text-fill: #d97706; -fx-font-weight: bold;");
                            break;
                        default:
                            setStyle("-fx-text-fill: #475569;");
                            break;
                    }
                }
            }
        });

        colCurrentGuest.setCellValueFactory(data -> new SimpleStringProperty(getOccupancyDetail(data.getValue())));
    }

    private String getOccupancyDetail(Room room) {
        if (room == null || room.getRoomId() == null) return "-";
        if (room.getRoomStatus() == RoomStatus.MAINTENANCE) {
            return "Under Maintenance / Out of Service";
        }

        Booking active = DataStore.getInstance().getBookings().stream()
                .filter(b -> b.getRoomId() != null && b.getRoomId().equals(room.getRoomId()))
                .filter(b -> b.getStatus() == BookingStatus.CHECKED_IN || b.getStatus() == BookingStatus.CONFIRMED)
                .findFirst()
                .orElse(null);

        if (active != null) {
            Client client = DataStore.getInstance().findClientById(active.getClientId());
            String name = client != null ? client.getFullName() : "Client #" + active.getClientId();
            String statusNote = active.getStatus() == BookingStatus.CHECKED_IN ? "Checked-In" : "Booked / Reserved";
            return name + " (" + statusNote + " | " + active.getBookingNumber() + " | " + active.getStartDate() + " to " + active.getEndDate() + ")";
        }

        return "Vacant - Ready for Booking";
    }

    private boolean isRoomAccessibleToCurrentUser(Room room) {
        if (room == null) return false;
        User current = org.apache.maven.archetypes.hotelflow.Util.UserSession.getInstance().getCurrentUser();
        if (current == null || current.getRole() == Role.ADMINISTRATOR) {
            return true;
        }
        if (current.getRole() == Role.OWNER) {
            if (room.getHotelId() == null) return false;
            Hotel h = DataStore.getInstance().findHotelById(room.getHotelId());
            return h != null && h.getOwnerId() != null && h.getOwnerId().equals(current.getUserId());
        }
        if (current.getRole() == Role.MANAGER || current.getRole() == Role.RECEPTIONIST) {
            return current.getHotelId() != null && current.getHotelId().equals(room.getHotelId());
        }
        return false;
    }

    private void loadRoomsData() {
        filteredRooms = new FilteredList<>(masterRooms, this::isRoomAccessibleToCurrentUser);
        roomsTable.setItems(filteredRooms);
        updateStatusMessage();
    }

    private java.util.List<Hotel> getAccessibleHotelsForCurrentUser() {
        User current = org.apache.maven.archetypes.hotelflow.Util.UserSession.getInstance().getCurrentUser();
        if (current == null || current.getRole() == Role.ADMINISTRATOR) {
            return new java.util.ArrayList<>(DataStore.getInstance().getHotels());
        }
        if (current.getRole() == Role.OWNER) {
            return DataStore.getInstance().getHotels().stream()
                    .filter(h -> h.getOwnerId() != null && h.getOwnerId().equals(current.getUserId()))
                    .collect(java.util.stream.Collectors.toList());
        }
        if ((current.getRole() == Role.MANAGER || current.getRole() == Role.RECEPTIONIST) && current.getHotelId() != null) {
            Hotel assigned = DataStore.getInstance().findHotelById(current.getHotelId());
            return assigned != null ? java.util.Collections.singletonList(assigned) : java.util.Collections.emptyList();
        }
        return java.util.Collections.emptyList();
    }

    private void setupFilters() {
        if (hotelFilterCombo != null) {
            Hotel allOption = new Hotel(null, null, null, "ALL Hotels", "", "", "") {
                @Override
                public String toString() { return "ALL Hotels"; }
            };
            java.util.List<Hotel> accessibleHotels = getAccessibleHotelsForCurrentUser();
            User current = org.apache.maven.archetypes.hotelflow.Util.UserSession.getInstance().getCurrentUser();
            if (current != null && (current.getRole() == Role.MANAGER || current.getRole() == Role.RECEPTIONIST)) {
                hotelFilterCombo.getItems().setAll(accessibleHotels);
                if (!accessibleHotels.isEmpty()) hotelFilterCombo.setValue(accessibleHotels.get(0));
                hotelFilterCombo.setDisable(true);
            } else {
                hotelFilterCombo.getItems().add(allOption);
                hotelFilterCombo.getItems().addAll(accessibleHotels);
                hotelFilterCombo.setValue(allOption);
            }
            hotelFilterCombo.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        }

        floorFilterCombo.getItems().addAll("ALL Floors", "Floor 1", "Floor 2", "Floor 3", "Floor 4");
        floorFilterCombo.setValue("ALL Floors");

        categoryFilterCombo.getItems().addAll("ALL Categories", "Standard", "Deluxe", "Suite");
        categoryFilterCombo.setValue("ALL Categories");

        statusFilterCombo.getItems().addAll("ALL Statuses", "AVAILABLE", "OCCUPIED", "MAINTENANCE");
        statusFilterCombo.setValue("ALL Statuses");

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        floorFilterCombo.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        categoryFilterCombo.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        statusFilterCombo.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
    }

    private Long getSelectedHotelFilterId() {
        Hotel selected = hotelFilterCombo != null ? hotelFilterCombo.getValue() : null;
        return selected != null ? selected.getHotelId() : null;
    }

    private void applyFilters() {
        DataStore.getInstance().syncRoomStatuses();
        String q = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
        Long selectedHotelId = getSelectedHotelFilterId();
        String floor = floorFilterCombo.getValue();
        String category = categoryFilterCombo.getValue();
        String status = statusFilterCombo.getValue();

        filteredRooms.setPredicate(room -> {
            if (!isRoomAccessibleToCurrentUser(room)) return false;

            boolean matchesHotel = selectedHotelId == null
                    || (room.getHotelId() != null && room.getHotelId().equals(selectedHotelId));

            boolean matchesSearch = q.isEmpty()
                    || (room.getRoomNumber() != null && room.getRoomNumber().toLowerCase().contains(q))
                    || String.valueOf(room.getRoomId()).contains(q)
                    || (room.getRoomCategory() != null && room.getRoomCategory().getName().toLowerCase().contains(q));

            boolean matchesFloor = floor == null || floor.equals("ALL Floors")
                    || ("Floor " + room.getFloor()).equalsIgnoreCase(floor);

            boolean matchesCategory = category == null || category.equals("ALL Categories")
                    || (room.getRoomCategory() != null && room.getRoomCategory().getName().equalsIgnoreCase(category));

            boolean matchesStatus = status == null || status.equals("ALL Statuses")
                    || (room.getRoomStatus() != null && room.getRoomStatus().name().equalsIgnoreCase(status));

            return matchesHotel && matchesSearch && matchesFloor && matchesCategory && matchesStatus;
        });

        roomsTable.refresh();
        updateStatusMessage();
        updateKpiCounts();
    }

    private void updateKpiCounts() {
        Long selectedHotelId = getSelectedHotelFilterId();
        java.util.List<Room> scoped = masterRooms.stream()
                .filter(this::isRoomAccessibleToCurrentUser)
                .filter(r -> selectedHotelId == null || (r.getHotelId() != null && r.getHotelId().equals(selectedHotelId)))
                .collect(java.util.stream.Collectors.toList());
        int total = scoped.size();
        long available = scoped.stream().filter(r -> r.getRoomStatus() == RoomStatus.AVAILABLE).count();
        long occupied = scoped.stream().filter(r -> r.getRoomStatus() == RoomStatus.OCCUPIED).count();
        long maintenance = scoped.stream().filter(r -> r.getRoomStatus() == RoomStatus.MAINTENANCE).count();

        lblTotalRooms.setText(String.valueOf(total));
        lblAvailableRooms.setText(String.valueOf(available));
        lblOccupiedRooms.setText(String.valueOf(occupied));
        lblMaintenanceRooms.setText(String.valueOf(maintenance));
    }

    private void updateStatusMessage() {
        Long selectedHotelId = getSelectedHotelFilterId();
        long scopedTotal = masterRooms.stream()
                .filter(this::isRoomAccessibleToCurrentUser)
                .filter(r -> selectedHotelId == null || (r.getHotelId() != null && r.getHotelId().equals(selectedHotelId)))
                .count();
        statusMessageLabel.setText("Showing " + filteredRooms.size() + " of " + scopedTotal + " hotel rooms.");
    }

    @FXML
    private void handleResetFilters() {
        searchField.clear();
        if (hotelFilterCombo != null && !hotelFilterCombo.isDisabled() && !hotelFilterCombo.getItems().isEmpty()) {
            hotelFilterCombo.setValue(hotelFilterCombo.getItems().get(0));
        }
        floorFilterCombo.setValue("ALL Floors");
        categoryFilterCombo.setValue("ALL Categories");
        statusFilterCombo.setValue("ALL Statuses");
        applyFilters();
    }

    @FXML
    private void handleToggleMaintenance() {
        Room selected = roomsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a room from the table first.");
            return;
        }

        if (selected.getRoomStatus() == RoomStatus.OCCUPIED) {
            showAlert(Alert.AlertType.ERROR, "Room Occupied",
                    "Room #" + selected.getRoomNumber() + " is currently occupied by a staying guest. Cannot put into maintenance.");
            return;
        }

        if (selected.getRoomStatus() == RoomStatus.AVAILABLE) {
            selected.updateStatus(RoomStatus.MAINTENANCE);
            DataStore.getInstance().updateRoom(selected);
            showAlert(Alert.AlertType.INFORMATION, "Status Changed", "Room #" + selected.getRoomNumber() + " is now marked UNDER MAINTENANCE.");
        } else {
            selected.updateStatus(RoomStatus.AVAILABLE);
            DataStore.getInstance().updateRoom(selected);
            showAlert(Alert.AlertType.INFORMATION, "Status Changed", "Room #" + selected.getRoomNumber() + " is now marked AVAILABLE (Clean/Ready).");
        }

        roomsTable.refresh();
        updateKpiCounts();
        applyFilters();
    }

    @FXML
    private void handleNewRoom() {
        Dialog<Room> dialog = new Dialog<>();
        dialog.setTitle("Add New Hotel Room");
        dialog.setHeaderText("Register a new room into the hotel inventory (FR-08)");

        ButtonType saveButtonType = new ButtonType("Add Room", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 20, 10, 10));

        User currentUser = org.apache.maven.archetypes.hotelflow.Util.UserSession.getInstance().getCurrentUser();

        ComboBox<Hotel> hotelCombo = new ComboBox<>();
        if (currentUser != null && currentUser.getRole() == Role.OWNER) {
            DataStore.getInstance().getHotels().stream()
                    .filter(h -> h.getOwnerId() != null && h.getOwnerId().equals(currentUser.getUserId()))
                    .forEach(hotelCombo.getItems()::add);
        } else if (currentUser != null && currentUser.getRole() == Role.MANAGER && currentUser.getHotelId() != null) {
            Hotel assigned = DataStore.getInstance().findHotelById(currentUser.getHotelId());
            if (assigned != null) {
                hotelCombo.getItems().add(assigned);
                hotelCombo.setDisable(true);
            }
        } else {
            hotelCombo.getItems().addAll(DataStore.getInstance().getHotels());
        }
        if (!hotelCombo.getItems().isEmpty()) {
            Long activeFilterId = getSelectedHotelFilterId();
            Hotel preselected = activeFilterId != null
                    ? hotelCombo.getItems().stream().filter(h -> activeFilterId.equals(h.getHotelId())).findFirst().orElse(hotelCombo.getItems().get(0))
                    : hotelCombo.getItems().get(0);
            hotelCombo.setValue(preselected);
        }

        TextField roomNumField = new TextField();
        roomNumField.setPromptText("e.g. 205");

        TextField floorField = new TextField();
        floorField.setPromptText("e.g. 2");

        ComboBox<RoomCategory> catCombo = new ComboBox<>();
        catCombo.getItems().addAll(DataStore.getInstance().getRoomCategories());
        if (!catCombo.getItems().isEmpty()) {
            catCombo.setValue(catCombo.getItems().get(0));
        }

        grid.add(new Label("Hotel *:"), 0, 0);
        grid.add(hotelCombo, 1, 0);
        grid.add(new Label("Room Number *:"), 0, 1);
        grid.add(roomNumField, 1, 1);
        grid.add(new Label("Floor *:"), 0, 2);
        grid.add(floorField, 1, 2);
        grid.add(new Label("Category *:"), 0, 3);
        grid.add(catCombo, 1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                try {
                    Hotel selectedHotel = hotelCombo.getValue();
                    if (selectedHotel == null) {
                        showAlert(Alert.AlertType.ERROR, "Hotel Required", "Please select a hotel first.");
                        return null;
                    }
                    String num = roomNumField.getText().trim();
                    int floor = Integer.parseInt(floorField.getText().trim());
                    Integer.parseInt(num);

                    // Duplicate Room Number check within the same hotel
                    boolean duplicateInHotel = DataStore.getInstance().getRooms().stream()
                            .anyMatch(r -> r.getHotelId() != null && r.getHotelId().equals(selectedHotel.getHotelId())
                                    && r.getRoomNumber() != null && r.getRoomNumber().equalsIgnoreCase(num));
                    if (duplicateInHotel) {
                        showAlert(Alert.AlertType.ERROR, "Duplicate", "Room #" + num + " already exists in " + selectedHotel.getName() + "!");
                        return null;
                    }

                    RoomCategory cat = catCombo.getValue();
                    if (cat == null && !DataStore.getInstance().getRoomCategories().isEmpty()) {
                        cat = DataStore.getInstance().getRoomCategories().get(0);
                    }

                    return new Room(null, selectedHotel.getHotelId(), cat, num, floor, RoomStatus.AVAILABLE);
                } catch (Exception ex) {
                    showAlert(Alert.AlertType.ERROR, "Invalid Input", "Please enter valid numeric room number and floor.");
                    return null;
                }
            }
            return null;
        });

        Optional<Room> result = dialog.showAndWait();
        result.ifPresent(newRoom -> {
            DataStore.getInstance().addRoom(newRoom);
            applyFilters();
            showAlert(Alert.AlertType.INFORMATION, "Room Added", "Room #" + newRoom.getRoomNumber() + " registered successfully!");
        });
    }

    @FXML
    private void handleManagePricing() {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Manage Room Category Rates");
        dialog.setHeaderText("Manager Control: Configure base nightly rates per room category");

        ButtonType updateBtn = new ButtonType("Update Rate", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(updateBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new javafx.geometry.Insets(20, 20, 10, 10));

        ComboBox<RoomCategory> catCombo = new ComboBox<>();
        catCombo.getItems().addAll(DataStore.getInstance().getRoomCategories());
        if (!catCombo.getItems().isEmpty()) {
            catCombo.setValue(catCombo.getItems().get(0));
        }

        catCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(RoomCategory item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getName() + " (Current: €" + String.format(java.util.Locale.US, "%.2f", item.getBasePrice()) + ")");
            }
        });
        catCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(RoomCategory item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getName() + " (Current: €" + String.format(java.util.Locale.US, "%.2f", item.getBasePrice()) + ")");
            }
        });

        TextField priceField = new TextField();
        if (catCombo.getValue() != null) {
            priceField.setText(String.format(java.util.Locale.US, "%.2f", catCombo.getValue().getBasePrice()));
        }

        catCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                priceField.setText(String.format(java.util.Locale.US, "%.2f", newVal.getBasePrice()));
            }
        });

        grid.add(new Label("Select Room Category:"), 0, 0);
        grid.add(catCombo, 1, 0);
        grid.add(new Label("New Base Nightly Price (€):"), 0, 1);
        grid.add(priceField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == updateBtn) {
                RoomCategory selected = catCombo.getValue();
                if (selected == null) {
                    showAlert(Alert.AlertType.ERROR, "Selection Required", "Please select a category.");
                    return false;
                }

                try {
                    double newPrice = Double.parseDouble(priceField.getText().trim());
                    if (newPrice < 0) throw new NumberFormatException();

                    boolean updated = DataStore.getInstance().updateRoomCategoryPrice(selected.getRoomCategoryId(), newPrice);
                    return updated;
                } catch (Exception ex) {
                    showAlert(Alert.AlertType.ERROR, "Invalid Input", "Please enter a valid positive numeric price.");
                    return false;
                }
            }
            return false;
        });

        Optional<Boolean> result = dialog.showAndWait();
        result.ifPresent(updated -> {
            if (updated) {
                applyFilters();
                roomsTable.refresh();
                showAlert(Alert.AlertType.INFORMATION, "Rates Updated",
                        "Room category pricing successfully updated and applied to all associated hotel rooms!");
            }
        });
    }

    @FXML
    private void handleRateRoom() {
        Room selected = roomsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a room from the table first.");
            return;
        }

        Dialog<org.apache.maven.archetypes.hotelflow.Model.RoomRating> dialog = new Dialog<>();
        dialog.setTitle("Rate Room Condition (FR-19)");
        dialog.setHeaderText("Inspect and record quality rating for Room #" + selected.getRoomNumber());

        ButtonType saveBtn = new ButtonType("Save Rating", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new javafx.geometry.Insets(20, 20, 10, 10));

        ComboBox<Integer> scoreCombo = new ComboBox<>();
        scoreCombo.getItems().addAll(5, 4, 3, 2, 1);
        scoreCombo.setValue(5);

        TextField commentField = new TextField();
        commentField.setPromptText("e.g. Spotless clean, AC working, fresh towels");

        grid.add(new Label("Room:"), 0, 0);
        grid.add(new Label("Room #" + selected.getRoomNumber() + " (" + (selected.getRoomCategory() != null ? selected.getRoomCategory().getName() : "Standard") + ")"), 1, 0);
        grid.add(new Label("Rating (1 to 5 Stars) *:"), 0, 1);
        grid.add(scoreCombo, 1, 1);
        grid.add(new Label("Inspection Notes:"), 0, 2);
        grid.add(commentField, 1, 2);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == saveBtn) {
                int score = scoreCombo.getValue();
                String comment = commentField.getText() != null ? commentField.getText().trim() : "";
                return DataStore.getInstance().addRoomRating(selected.getRoomId(), score, comment);
            }
            return null;
        });

        dialog.showAndWait().ifPresent(rr -> {
            double avg = DataStore.getInstance().getRoomAverageRating(selected.getRoomId());
            showAlert(Alert.AlertType.INFORMATION, "Rating Saved",
                    "Room #" + selected.getRoomNumber() + " rated with " + rr.getScore() + " ★!\n" +
                    String.format(java.util.Locale.US, "Current average room rating: ★ %.1f / 5.0", avg));
        });
    }

    @FXML
    private void handleRefresh() {
        DataStore.getInstance().syncRoomStatuses();
        searchField.clear();
        applyFilters();
        roomsTable.refresh();
        updateKpiCounts();
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
