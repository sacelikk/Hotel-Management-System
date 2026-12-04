package org.apache.maven.archetypes.hotelflow.Controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.apache.maven.archetypes.hotelflow.Model.*;
import org.apache.maven.archetypes.hotelflow.Util.DataStore;
import org.apache.maven.archetypes.hotelflow.Util.UserSession;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class NewReservationDialogController {

    @FXML private Label hotelScopeLabel;
    @FXML private ComboBox<Client> clientCombo;
    @FXML private ComboBox<Room> roomCombo;
    @FXML private DatePicker checkInDatePicker;
    @FXML private DatePicker checkOutDatePicker;
    @FXML private ComboBox<BookingType> bookingTypeCombo;
    @FXML private ComboBox<CancellationType> cancellationTypeCombo;
    @FXML private Label errorLabel;

    private Booking createdBooking;
    private boolean saved = false;

    @FXML
    public void initialize() {
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        errorLabel.setVisible(false);

        bookingTypeCombo.getItems().setAll(BookingType.values());
        bookingTypeCombo.setValue(BookingType.STANDARD);

        cancellationTypeCombo.getItems().setAll(CancellationType.values());
        cancellationTypeCombo.setValue(CancellationType.FREE);

        checkInDatePicker.setValue(LocalDate.now());
        checkOutDatePicker.setValue(LocalDate.now().plusDays(2));

        loadClientsAndScopedRooms(DataStore.getInstance().getClients());
    }

    public void setAvailableClients(List<Client> clients) {
        loadClientsAndScopedRooms(clients != null ? clients : DataStore.getInstance().getClients());
    }

    private void loadClientsAndScopedRooms(List<Client> clients) {
        User currentUser = UserSession.getInstance().getCurrentUser();

        List<Client> scopedClients = clients.stream()
                .filter(c -> {
                    if (currentUser == null || currentUser.getRole() == Role.ADMINISTRATOR) {
                        return true;
                    }
                    if (currentUser.getRole() == Role.OWNER) {
                        Hotel h = c.getHotelId() != null ? DataStore.getInstance().findHotelById(c.getHotelId()) : null;
                        return h != null && h.getOwnerId() != null && h.getOwnerId().equals(currentUser.getUserId());
                    }
                    return currentUser.getHotelId() != null && currentUser.getHotelId().equals(c.getHotelId());
                })
                .collect(Collectors.toList());

        clientCombo.getItems().setAll(scopedClients);
        if (!scopedClients.isEmpty()) {
            clientCombo.setValue(scopedClients.get(0));
        } else {
            clientCombo.setPromptText("No clients registered in this hotel");
        }

        List<Room> scopedRooms = DataStore.getInstance().getRooms().stream()
                .filter(r -> r.getRoomStatus() != RoomStatus.MAINTENANCE)
                .filter(r -> {
                    if (currentUser == null || currentUser.getRole() == Role.ADMINISTRATOR) {
                        return true;
                    }
                    if (currentUser.getRole() == Role.OWNER) {
                        Hotel h = r.getHotelId() != null ? DataStore.getInstance().findHotelById(r.getHotelId()) : null;
                        return h != null && h.getOwnerId() != null && h.getOwnerId().equals(currentUser.getUserId());
                    }
                    return currentUser.getHotelId() != null && currentUser.getHotelId().equals(r.getHotelId());
                })
                .collect(Collectors.toList());

        roomCombo.getItems().setAll(scopedRooms);
        if (!scopedRooms.isEmpty()) {
            roomCombo.setValue(scopedRooms.get(0));
        } else {
            roomCombo.setPromptText("No rooms registered in this hotel");
        }

        if (hotelScopeLabel != null && currentUser != null && currentUser.getHotelId() != null) {
            Hotel h = DataStore.getInstance().findHotelById(currentUser.getHotelId());
            if (h != null) {
                hotelScopeLabel.setText("Booking for hotel: " + h.getName() + " (only rooms in this hotel are shown).");
            }
        }
    }

    @FXML
    private void handleSave() {
        errorLabel.setVisible(false);

        Client matchedClient = clientCombo.getValue();
        Room selectedRoom = roomCombo.getValue();
        LocalDate checkIn = checkInDatePicker.getValue();
        LocalDate checkOut = checkOutDatePicker.getValue();

        if (matchedClient == null) {
            showError("Please select a registered client (add one in Clients tab if needed).");
            return;
        }

        if (selectedRoom == null) {
            showError("No room selected! Please make sure your hotel has rooms registered in Rooms & Status.");
            return;
        }

        if (checkIn == null || checkOut == null) {
            showError("Please select both Check-In and Check-Out dates.");
            return;
        }

        // 1. Tarih Doğrulamaları (FR-11: check-out must be strictly after check-in)
        if (checkIn.isBefore(LocalDate.now())) {
            showError("Check-In date cannot be in the past.");
            return;
        }

        if (!checkOut.isAfter(checkIn)) {
            showError("Check-Out date must be strictly after Check-In date.");
            return;
        }

        // 2. Bakımdaki oda kontrolü
        if (selectedRoom.getRoomStatus() == RoomStatus.MAINTENANCE) {
            showError("Room #" + selectedRoom.getRoomNumber() + " is currently under MAINTENANCE.");
            return;
        }

        // 3. Oda Çakışma Kontrolü (FR-11: Room Availability / Conflict Check)
        Booking conflict = DataStore.getInstance().findConflictingBooking(selectedRoom.getRoomId(), checkIn, checkOut, null);
        if (conflict != null) {
            showError("Room #" + selectedRoom.getRoomNumber() + " is not available! Conflicts with active Booking " +
                    conflict.getBookingNumber() + " (" + conflict.getStartDate() + " to " + conflict.getEndDate() + ").");
            return;
        }

        // 4. Riskli Müşteri Uyarısı (FR-12: Risky Client Notification)
        if (matchedClient.isRisky()) {
            Alert warningAlert = new Alert(Alert.AlertType.CONFIRMATION);
            warningAlert.setTitle("Warning: Risky Client (FR-12)");
            warningAlert.setHeaderText("Guest Flagged as Risky / Blacklisted");
            String reason = matchedClient.getRiskReason() != null ? matchedClient.getRiskReason() : "No reason provided";
            warningAlert.setContentText("Client: " + matchedClient.getFullName() +
                    "\nFlag Reason: " + reason +
                    "\n\nDo you want to proceed and finalize this reservation?");

            Optional<ButtonType> choice = warningAlert.showAndWait();
            if (choice.isEmpty() || choice.get() != ButtonType.OK) {
                showError("Reservation cancelled due to risky client policy.");
                return;
            }
        }

        BookingType bType = bookingTypeCombo.getValue();
        CancellationType cType = cancellationTypeCombo.getValue();

        User currentUser = UserSession.getInstance().getCurrentUser();
        Long receptionistId = (currentUser != null && currentUser.getUserId() != null) ? currentUser.getUserId() : 4L;

        this.createdBooking = new Booking(null, null, matchedClient.getClientId(), selectedRoom.getRoomId(), receptionistId, bType, cType, checkIn, checkOut);
        this.saved = true;

        closeWindow();
    }

    @FXML
    private void handleCancel() {
        this.saved = false;
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) clientCombo.getScene().getWindow();
        stage.close();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }

    public boolean isSaved() {
        return saved;
    }

    public Booking getCreatedBooking() {
        return createdBooking;
    }
}
