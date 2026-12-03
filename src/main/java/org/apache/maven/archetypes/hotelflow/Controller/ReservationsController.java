package org.apache.maven.archetypes.hotelflow.Controller;

import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.apache.maven.archetypes.hotelflow.Model.Booking;
import org.apache.maven.archetypes.hotelflow.Model.BookingStatus;
import org.apache.maven.archetypes.hotelflow.Model.BookingType;
import org.apache.maven.archetypes.hotelflow.Model.CancellationType;
import org.apache.maven.archetypes.hotelflow.Model.CheckIn;
import org.apache.maven.archetypes.hotelflow.Model.CheckInStatus;
import org.apache.maven.archetypes.hotelflow.Util.DataStore;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class ReservationsController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private TableView<Booking> bookingsTable;
    @FXML private TableColumn<Booking, String> colBookingNumber;
    @FXML private TableColumn<Booking, Long> colClientId;
    @FXML private TableColumn<Booking, Long> colRoomId;
    @FXML private TableColumn<Booking, LocalDate> colStartDate;
    @FXML private TableColumn<Booking, LocalDate> colEndDate;
    @FXML private TableColumn<Booking, BookingType> colType;
    @FXML private TableColumn<Booking, CancellationType> colCancellation;
    @FXML private TableColumn<Booking, BookingStatus> colStatus;
    @FXML private Label tableStatusLabel;

    private final ObservableList<Booking> masterBookingList = DataStore.getInstance().getBookings();
    private FilteredList<Booking> filteredBookingList;

    @FXML
    public void initialize() {
        setupTableColumns();
        loadBookingData();
        setupFilters();
    }

    private void setupTableColumns() {
        colBookingNumber.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getBookingNumber()));

        colClientId.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getClientId()));
        colClientId.setCellFactory(col -> new TableCell<Booking, Long>() {
            @Override
            protected void updateItem(Long clientId, boolean empty) {
                super.updateItem(clientId, empty);
                if (empty || clientId == null) {
                    setText(null);
                } else {
                    org.apache.maven.archetypes.hotelflow.Model.Client c = DataStore.getInstance().findClientById(clientId);
                    setText(c != null ? c.getFullName() + " (#" + clientId + ")" : "Client #" + clientId);
                }
            }
        });

        colRoomId.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getRoomId()));
        colRoomId.setCellFactory(col -> new TableCell<Booking, Long>() {
            @Override
            protected void updateItem(Long roomId, boolean empty) {
                super.updateItem(roomId, empty);
                if (empty || roomId == null) {
                    setText(null);
                } else {
                    org.apache.maven.archetypes.hotelflow.Model.Room r = DataStore.getInstance().findRoomById(roomId);
                    setText(r != null ? "Room #" + r.getRoomNumber() : "Room #" + roomId);
                }
            }
        });

        colStartDate.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getStartDate()));

        colEndDate.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getEndDate()));

        colType.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getBookingType()));

        colCancellation.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getCancellationType()));

        colStatus.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getStatus()));

        colStatus.setCellFactory(col -> new TableCell<Booking, BookingStatus>() {
            @Override
            protected void updateItem(BookingStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.name());
                    switch (item) {
                        case CONFIRMED:
                            setStyle("-fx-text-fill: #0369a1; -fx-font-weight: bold;");
                            break;
                        case CHECKED_IN:
                            setStyle("-fx-text-fill: #15803d; -fx-font-weight: bold;");
                            break;
                        case CANCELLED:
                            setStyle("-fx-text-fill: #b91c1c; -fx-font-weight: bold;");
                            break;
                        case COMPLETED:
                            setStyle("-fx-text-fill: #64748b; -fx-font-weight: bold;");
                            break;
                        default:
                            setStyle("-fx-text-fill: #475569;");
                            break;
                    }
                }
            }
        });
    }

    private boolean isBookingAccessibleToCurrentUser(Booking booking) {
        if (booking == null) return false;
        org.apache.maven.archetypes.hotelflow.Model.User current =
                org.apache.maven.archetypes.hotelflow.Util.UserSession.getInstance().getCurrentUser();
        if (current == null || current.getRole() == org.apache.maven.archetypes.hotelflow.Model.Role.ADMINISTRATOR) {
            return true;
        }
        org.apache.maven.archetypes.hotelflow.Model.Room room =
                booking.getRoomId() != null ? DataStore.getInstance().findRoomById(booking.getRoomId()) : null;
        if (room == null || room.getHotelId() == null) {
            return false;
        }
        if (current.getRole() == org.apache.maven.archetypes.hotelflow.Model.Role.OWNER) {
            org.apache.maven.archetypes.hotelflow.Model.Hotel h = DataStore.getInstance().findHotelById(room.getHotelId());
            return h != null && h.getOwnerId() != null && h.getOwnerId().equals(current.getUserId());
        }
        return current.getHotelId() != null && current.getHotelId().equals(room.getHotelId());
    }

    private void loadBookingData() {
        filteredBookingList = new FilteredList<>(masterBookingList, this::isBookingAccessibleToCurrentUser);
        bookingsTable.setItems(filteredBookingList);
        updateStatusLabel();
    }

    private void setupFilters() {
        statusFilterCombo.getItems().addAll("ALL", "CONFIRMED", "CHECKED_IN", "CANCELLED", "PENDING", "COMPLETED");
        statusFilterCombo.setValue("ALL");

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilter());
        statusFilterCombo.valueProperty().addListener((obs, oldVal, newVal) -> applyFilter());
    }

    private void applyFilter() {
        String searchText = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String statusFilter = statusFilterCombo.getValue();

        filteredBookingList.setPredicate(booking -> {
            if (!isBookingAccessibleToCurrentUser(booking)) return false;

            org.apache.maven.archetypes.hotelflow.Model.Client c =
                    booking.getClientId() != null ? DataStore.getInstance().findClientById(booking.getClientId()) : null;
            boolean matchesSearch = searchText.isEmpty()
                    || (booking.getBookingNumber() != null && booking.getBookingNumber().toLowerCase().contains(searchText))
                    || String.valueOf(booking.getClientId()).contains(searchText)
                    || (c != null && c.getFullName() != null && c.getFullName().toLowerCase().contains(searchText));

            boolean matchesStatus = statusFilter == null
                    || statusFilter.equals("ALL")
                    || booking.getStatus().name().equalsIgnoreCase(statusFilter);

            return matchesSearch && matchesStatus;
        });

        updateStatusLabel();
    }

    private void updateStatusLabel() {
        tableStatusLabel.setText("Total Bookings: " + filteredBookingList.size());
    }

    @FXML
    private void handleResetFilters() {
        searchField.clear();
        statusFilterCombo.setValue("ALL");
        applyFilter();
        bookingsTable.refresh();
    }

    @FXML
    private void handleCancelBooking() {
        Booking selected = bookingsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a booking to cancel.");
            return;
        }

        if (selected.getStatus() == BookingStatus.CANCELLED) {
            showAlert(Alert.AlertType.INFORMATION, "Already Cancelled", "This booking is already cancelled.");
            return;
        }

        if (selected.getStatus() == BookingStatus.COMPLETED) {
            showAlert(Alert.AlertType.ERROR, "Cannot Cancel", "Booking " + selected.getBookingNumber() + " is already COMPLETED (checked out) and cannot be cancelled.");
            return;
        }

        DataStore.getInstance().cancelBooking(selected, CancellationType.FREE);
        bookingsTable.refresh();
        showAlert(Alert.AlertType.INFORMATION, "Cancelled", "Booking " + selected.getBookingNumber() + " has been cancelled.");
    }

    @FXML
    private void handleCheckInSelected() {
        Booking selected = bookingsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a booking for check-in.");
            return;
        }

        if (selected.getStatus() == BookingStatus.CANCELLED) {
            showAlert(Alert.AlertType.ERROR, "Cannot Check-In", "Cannot check-in: Booking " + selected.getBookingNumber() + " is CANCELLED.");
            return;
        }

        if (selected.getStatus() == BookingStatus.COMPLETED) {
            showAlert(Alert.AlertType.ERROR, "Cannot Check-In", "Cannot check-in: Booking " + selected.getBookingNumber() + " is already COMPLETED (checked out).");
            return;
        }

        if (selected.getStatus() == BookingStatus.CHECKED_IN) {
            showAlert(Alert.AlertType.INFORMATION, "Already Checked-In", "Client is already checked-in.");
            return;
        }

        TextInputDialog formDialog = new TextInputDialog("ID/Passport Verified | Registration Form Signed | Keycard Issued");
        formDialog.setTitle("Check-In Registration Form (FR-15 / FR-18)");
        formDialog.setHeaderText("Guest Arrival Form Content for Booking " + selected.getBookingNumber());
        formDialog.setContentText("Form Content / Notes:");
        java.util.Optional<String> formInput = formDialog.showAndWait();
        if (formInput.isEmpty()) {
            return;
        }

        CheckIn checkIn = DataStore.getInstance().performCheckIn(selected.getBookingId(), formInput.get().trim());

        if (checkIn != null) {
            bookingsTable.refresh();
            showAlert(Alert.AlertType.INFORMATION, "Check-In Success",
                    "Arrival registered for Booking " + selected.getBookingNumber() + "!\n" +
                    "Check-In Record #" + checkIn.getCheckInId() + " has been created on Check-In Desk.");
        } else {
            showAlert(Alert.AlertType.WARNING, "Already Active",
                    "Booking " + selected.getBookingNumber() + " is already active in the hotel.");
        }
    }

    @FXML
    private void handleNewReservation() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    org.apache.maven.archetypes.hotelflow.HelloApplication.class.getResource("new-reservation-dialog.fxml")
            );
            javafx.scene.Parent root = loader.load();

            NewReservationDialogController controller = loader.getController();
            controller.setAvailableClients(DataStore.getInstance().getClients());

            Stage dialogStage = new Stage();
            dialogStage.setTitle("New Reservation - HotelFlow");
            dialogStage.initModality(javafx.stage.Modality.WINDOW_MODAL);
            dialogStage.initOwner(bookingsTable.getScene().getWindow());
            dialogStage.setScene(new javafx.scene.Scene(root));
            dialogStage.setResizable(false);
            dialogStage.showAndWait();

            if (controller.isSaved()) {
                Booking newBooking = controller.getCreatedBooking();
                newBooking.setBookingId(null);
                newBooking.setStatus(BookingStatus.CONFIRMED);

                DataStore.getInstance().addBooking(newBooking);
                applyFilter();
                bookingsTable.refresh();

                showAlert(Alert.AlertType.INFORMATION, "Success", "Reservation " + newBooking.getBookingNumber() + " created successfully!");
            }
        } catch (java.io.IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Could not open reservation dialog: " + e.getMessage());
        }
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
