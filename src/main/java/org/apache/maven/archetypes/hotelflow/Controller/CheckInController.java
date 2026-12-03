package org.apache.maven.archetypes.hotelflow.Controller;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.apache.maven.archetypes.hotelflow.Model.Booking;
import org.apache.maven.archetypes.hotelflow.Model.BookingStatus;
import org.apache.maven.archetypes.hotelflow.Model.CheckIn;
import org.apache.maven.archetypes.hotelflow.Model.CheckInStatus;
import org.apache.maven.archetypes.hotelflow.Util.DataStore;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class CheckInController {

    @FXML private TextField searchField;
    @FXML private TableView<CheckIn> checkInTable;
    @FXML private TableColumn<CheckIn, Long> colCheckInId;
    @FXML private TableColumn<CheckIn, Long> colBookingId;
    @FXML private TableColumn<CheckIn, String> colRoomNumber;
    @FXML private TableColumn<CheckIn, String> colCheckInTime;
    @FXML private TableColumn<CheckIn, String> colCheckOutTime;
    @FXML private TableColumn<CheckIn, CheckInStatus> colStatus;
    @FXML private Label statusMessageLabel;

    private final ObservableList<CheckIn> masterList = DataStore.getInstance().getCheckIns();
    private FilteredList<CheckIn> filteredList;
    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    @FXML
    public void initialize() {
        setupColumns();
        loadFrontDeskData();
        setupSearch();
    }

    private void setupColumns() {
        colCheckInId.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getCheckInId()));
        colBookingId.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getBookingId()));
        colRoomNumber.setCellValueFactory(data -> {
            Long bId = data.getValue().getBookingId();
            Booking booking = DataStore.getInstance().findBookingById(bId);
            if (booking != null && booking.getRoomId() != null) {
                org.apache.maven.archetypes.hotelflow.Model.Room r = DataStore.getInstance().findRoomById(booking.getRoomId());
                if (r != null && r.getRoomNumber() != null) {
                    return new SimpleStringProperty("Room #" + r.getRoomNumber());
                }
                return new SimpleStringProperty("Room #" + booking.getRoomId());
            }
            return new SimpleStringProperty("-");
        });

        colCheckInTime.setCellValueFactory(data -> {
            LocalDateTime time = data.getValue().getActualCheckInTime();
            return new SimpleStringProperty(time != null ? time.format(timeFormatter) : "-");
        });

        colCheckOutTime.setCellValueFactory(data -> {
            LocalDateTime time = data.getValue().getActualCheckOutTime();
            return new SimpleStringProperty(time != null ? time.format(timeFormatter) : "Still Staying");
        });

        colStatus.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getStatus()));

        colStatus.setCellFactory(col -> new TableCell<CheckIn, CheckInStatus>() {
            @Override
            protected void updateItem(CheckInStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.name());
                    if (item == CheckInStatus.CHECKED_IN) {
                        setStyle("-fx-text-fill: #15803d; -fx-font-weight: bold;");
                    } else if (item == CheckInStatus.CHECKED_OUT) {
                        setStyle("-fx-text-fill: #64748b; -fx-font-weight: normal;");
                    } else {
                        setStyle("-fx-text-fill: #b91c1c; -fx-font-weight: bold;");
                    }
                }
            }
        });
    }

    private boolean isCheckInAccessibleToCurrentUser(CheckIn item) {
        if (item == null) return false;
        org.apache.maven.archetypes.hotelflow.Model.User current =
                org.apache.maven.archetypes.hotelflow.Util.UserSession.getInstance().getCurrentUser();
        if (current == null || current.getRole() == org.apache.maven.archetypes.hotelflow.Model.Role.ADMINISTRATOR) {
            return true;
        }
        Booking b = DataStore.getInstance().findBookingById(item.getBookingId());
        if (b == null || b.getRoomId() == null) return false;
        org.apache.maven.archetypes.hotelflow.Model.Room r = DataStore.getInstance().findRoomById(b.getRoomId());
        if (r == null || r.getHotelId() == null) return false;
        if (current.getRole() == org.apache.maven.archetypes.hotelflow.Model.Role.OWNER) {
            org.apache.maven.archetypes.hotelflow.Model.Hotel h = DataStore.getInstance().findHotelById(r.getHotelId());
            return h != null && h.getOwnerId() != null && h.getOwnerId().equals(current.getUserId());
        }
        return current.getHotelId() != null && current.getHotelId().equals(r.getHotelId());
    }

    private void loadFrontDeskData() {
        filteredList = new FilteredList<>(masterList, this::isCheckInAccessibleToCurrentUser);
        checkInTable.setItems(filteredList);
        updateStatus("Displaying " + filteredList.size() + " front desk records.");
    }

    private void setupSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            String query = newVal == null ? "" : newVal.trim().toLowerCase();
            filteredList.setPredicate(item -> isCheckInAccessibleToCurrentUser(item) && (query.isEmpty()
                    || String.valueOf(item.getBookingId()).contains(query)
                    || String.valueOf(item.getCheckInId()).contains(query)));
            updateStatus("Found " + filteredList.size() + " matches.");
        });
    }

    @FXML
    private void handleRegisterArrival() {
        org.apache.maven.archetypes.hotelflow.Model.User currentUser =
                org.apache.maven.archetypes.hotelflow.Util.UserSession.getInstance().getCurrentUser();

        java.util.List<Booking> pendingBookings = DataStore.getInstance().getBookings().stream()
                .filter(b -> b.getStatus() == BookingStatus.CONFIRMED || b.getStatus() == BookingStatus.PENDING)
                .filter(b -> {
                    if (currentUser == null || currentUser.getRole() == org.apache.maven.archetypes.hotelflow.Model.Role.ADMINISTRATOR) {
                        return true;
                    }
                    org.apache.maven.archetypes.hotelflow.Model.Room r =
                            b.getRoomId() != null ? DataStore.getInstance().findRoomById(b.getRoomId()) : null;
                    if (r == null || r.getHotelId() == null) return false;
                    if (currentUser.getRole() == org.apache.maven.archetypes.hotelflow.Model.Role.OWNER) {
                        org.apache.maven.archetypes.hotelflow.Model.Hotel h = DataStore.getInstance().findHotelById(r.getHotelId());
                        return h != null && h.getOwnerId() != null && h.getOwnerId().equals(currentUser.getUserId());
                    }
                    return currentUser.getHotelId() != null && currentUser.getHotelId().equals(r.getHotelId());
                })
                .collect(java.util.stream.Collectors.toList());

        if (pendingBookings.isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "No Pending Arrivals",
                    "There are no CONFIRMED reservations waiting for Check-In in your hotel.\n" +
                    "Create a reservation in the 'Reservations' tab first.");
            return;
        }

        Dialog<CheckIn> dialog = new Dialog<>();
        dialog.setTitle("Register Guest Arrival (Check-In — FR-15)");
        dialog.setHeaderText("Select the arriving reservation and record check-in form details");

        ButtonType checkInBtn = new ButtonType("Confirm Check-In", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(checkInBtn, ButtonType.CANCEL);

        javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new javafx.geometry.Insets(20, 20, 10, 10));

        ComboBox<Booking> bookingCombo = new ComboBox<>();
        bookingCombo.getItems().addAll(pendingBookings);
        bookingCombo.setValue(pendingBookings.get(0));
        bookingCombo.setPrefWidth(340);

        javafx.util.Callback<ListView<Booking>, ListCell<Booking>> bookingCellFactory = lv -> new ListCell<>() {
            @Override
            protected void updateItem(Booking b, boolean empty) {
                super.updateItem(b, empty);
                if (empty || b == null) {
                    setText(null);
                } else {
                    org.apache.maven.archetypes.hotelflow.Model.Client c = DataStore.getInstance().findClientById(b.getClientId());
                    org.apache.maven.archetypes.hotelflow.Model.Room r = DataStore.getInstance().findRoomById(b.getRoomId());
                    String guest = c != null ? c.getFullName() : "Client #" + b.getClientId();
                    String roomNo = r != null ? "Room #" + r.getRoomNumber() : "Room #" + b.getRoomId();
                    setText(b.getBookingNumber() + " | " + guest + " | " + roomNo + " (" + b.getStartDate() + " → " + b.getEndDate() + ")");
                }
            }
        };
        bookingCombo.setCellFactory(bookingCellFactory);
        bookingCombo.setButtonCell(bookingCellFactory.call(null));

        TextField formField = new TextField("ID/Passport Verified | Registration Form Signed | Keycard Issued");
        formField.setPrefWidth(340);

        grid.add(new Label("Confirmed Reservation *:"), 0, 0);
        grid.add(bookingCombo, 1, 0);
        grid.add(new Label("Check-In Form Content:"), 0, 1);
        grid.add(formField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == checkInBtn) {
                Booking chosen = bookingCombo.getValue();
                if (chosen == null) return null;
                String notes = formField.getText() != null ? formField.getText().trim() : "";
                return DataStore.getInstance().performCheckIn(chosen.getBookingId(), notes);
            }
            return null;
        });

        dialog.showAndWait().ifPresent(arrival -> {
            searchField.clear();
            filteredList.setPredicate(this::isCheckInAccessibleToCurrentUser);
            checkInTable.refresh();
            updateStatus("Arrival registered: Room key assigned for Booking #" + arrival.getBookingId());
        });
    }

    @FXML
    private void handleCompleteCheckOut() {
        CheckIn selected = checkInTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select an active stay record to check-out.");
            return;
        }

        if (selected.getStatus() == CheckInStatus.CHECKED_OUT) {
            showAlert(Alert.AlertType.INFORMATION, "Already Completed", "This client has already checked out.");
            return;
        }

        boolean ok = DataStore.getInstance().performCheckOut(selected.getCheckInId());
        if (ok) {
            checkInTable.refresh();
            updateStatus("Check-Out completed for Booking #" + selected.getBookingId() + ". Room marked for cleaning/available.");
        }
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        filteredList.setPredicate(this::isCheckInAccessibleToCurrentUser);
        checkInTable.setItems(filteredList);
        checkInTable.refresh();
        updateStatus("Records refreshed. Total records: " + filteredList.size());
    }

    private void updateStatus(String msg) {
        statusMessageLabel.setText(msg);
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
