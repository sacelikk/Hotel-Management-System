package org.apache.maven.archetypes.hotelflow.Controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import org.apache.maven.archetypes.hotelflow.Model.*;
import org.apache.maven.archetypes.hotelflow.Service.ReportService;
import org.apache.maven.archetypes.hotelflow.Util.ActivityLogger;
import org.apache.maven.archetypes.hotelflow.Util.DataStore;
import org.apache.maven.archetypes.hotelflow.Util.UserSession;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * FR-16 through FR-21: Reports & Analytics Controller with Role-Based Access & Hotel Scoping.
 */
public class ReportsController {

    @FXML private Label lblAccessScope;
    @FXML private ComboBox<HotelOption> hotelFilterCombo;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;

    @FXML private Label lblTotalBookings;
    @FXML private Label lblOccupancyRate;
    @FXML private Label lblActiveGuests;
    @FXML private Label lblEstimatedRevenue;

    @FXML private PieChart bookingStatusPieChart;
    @FXML private BarChart<String, Number> weeklyActivityBarChart;

    @FXML private ComboBox<ReportService.ReportType> reportTypeCombo;
    @FXML private TextArea reportOutputArea;

    private final ReportService reportService = new ReportService();
    private Report lastGeneratedReport;

    private static class HotelOption {
        private final Long hotelId;
        private final String label;

        HotelOption(Long hotelId, String label) {
            this.hotelId = hotelId;
            this.label = label;
        }

        public Long getHotelId() { return hotelId; }

        @Override
        public String toString() { return label; }
    }

    @FXML
    public void initialize() {
        startDatePicker.setValue(LocalDate.now().minusDays(7));
        endDatePicker.setValue(LocalDate.now().plusDays(7));

        configureRoleBasedControls();
        updateAnalyticsView(startDatePicker.getValue(), endDatePicker.getValue());
        handleGenerateDetailedReport();
    }

    private void configureRoleBasedControls() {
        User current = UserSession.getInstance().getCurrentUser();
        Set<Long> accessibleHotelIds = reportService.getAccessibleHotelIds(current);

        // Configure allowed report types per FR-21
        List<ReportService.ReportType> allowedTypes = current != null
                ? reportService.getAllowedReportTypes(current)
                : List.of(ReportService.ReportType.values());
        reportTypeCombo.getItems().setAll(allowedTypes);
        if (!allowedTypes.isEmpty()) {
            reportTypeCombo.setValue(allowedTypes.get(0));
        }

        // Configure hotel scope dropdown
        hotelFilterCombo.getItems().clear();
        if (current == null || current.getRole() == Role.ADMINISTRATOR) {
            lblAccessScope.setText("Scope: All System Hotels (Administrator)");
            hotelFilterCombo.getItems().add(new HotelOption(null, "All Hotels"));
            for (Hotel h : DataStore.getInstance().getHotels()) {
                hotelFilterCombo.getItems().add(new HotelOption(h.getHotelId(), h.getName()));
            }
            hotelFilterCombo.setValue(hotelFilterCombo.getItems().get(0));
            hotelFilterCombo.setDisable(false);
        } else if (current.getRole() == Role.OWNER) {
            lblAccessScope.setText("Scope: Owned Hotels Only (Owner)");
            hotelFilterCombo.getItems().add(new HotelOption(null, "All My Owned Hotels"));
            for (Hotel h : DataStore.getInstance().getHotels()) {
                if (accessibleHotelIds != null && accessibleHotelIds.contains(h.getHotelId())) {
                    hotelFilterCombo.getItems().add(new HotelOption(h.getHotelId(), h.getName()));
                }
            }
            hotelFilterCombo.setValue(hotelFilterCombo.getItems().get(0));
            hotelFilterCombo.setDisable(false);
        } else {
            // MANAGER or RECEPTIONIST -> locked strictly to assigned hotel
            Hotel assigned = current.getHotelId() != null ? DataStore.getInstance().findHotelById(current.getHotelId()) : null;
            String hotelLabel = assigned != null ? assigned.getName() : "Assigned Hotel #" + current.getHotelId();
            String roleNote = current.getRole() == Role.RECEPTIONIST
                    ? "Scope: " + hotelLabel + " (Occupancy Only - Receptionist)"
                    : "Scope: " + hotelLabel + " (Manager)";
            lblAccessScope.setText(roleNote);
            HotelOption locked = new HotelOption(current.getHotelId(), hotelLabel);
            hotelFilterCombo.getItems().add(locked);
            hotelFilterCombo.setValue(locked);
            hotelFilterCombo.setDisable(true);
        }
    }

    private Set<Long> resolveEffectiveHotelScope() {
        User current = UserSession.getInstance().getCurrentUser();
        HotelOption selected = hotelFilterCombo != null ? hotelFilterCombo.getValue() : null;
        if (selected != null && selected.getHotelId() != null) {
            return Set.of(selected.getHotelId());
        }
        return reportService.getAccessibleHotelIds(current);
    }

    @FXML
    private void handleGenerateReport() {
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();

        if (start == null || end == null) {
            showAlert(Alert.AlertType.WARNING, "Missing Dates", "Please select both start and end dates.");
            return;
        }

        if (end.isBefore(start)) {
            showAlert(Alert.AlertType.ERROR, "Invalid Range", "End date cannot be earlier than start date.");
            return;
        }

        updateAnalyticsView(start, end);
        handleGenerateDetailedReport();
    }

    @FXML
    private void handleGenerateDetailedReport() {
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        if (start == null || end == null || end.isBefore(start)) {
            return;
        }

        ReportService.ReportType selectedType = reportTypeCombo.getValue();
        if (selectedType == null) {
            return;
        }

        User current = UserSession.getInstance().getCurrentUser();
        Long specificHotelId = hotelFilterCombo.getValue() != null ? hotelFilterCombo.getValue().getHotelId() : null;

        try {
            if (current != null) {
                lastGeneratedReport = reportService.generateReportForUser(current, selectedType, start, end, specificHotelId);
            } else {
                lastGeneratedReport = reportService.generateRoomOccupancyReport(start, end, resolveEffectiveHotelScope());
            }
            reportOutputArea.setText(lastGeneratedReport.getContent());
        } catch (SecurityException se) {
            reportOutputArea.setText("ACCESS DENIED: " + se.getMessage());
            showAlert(Alert.AlertType.ERROR, "Authorization Error (FR-21)", se.getMessage());
        }
    }

    @FXML
    private void handleExportReport() {
        if (lastGeneratedReport == null || reportOutputArea.getText().isBlank()) {
            showAlert(Alert.AlertType.WARNING, "No Report", "Please generate a report before exporting.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Report to Text File");
        chooser.setInitialFileName("hotelflow-report-" + LocalDate.now() + ".txt");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files (*.txt)", "*.txt"));

        File file = chooser.showSaveDialog(reportOutputArea.getScene().getWindow());
        if (file != null) {
            try {
                Files.writeString(file.toPath(), reportOutputArea.getText(), StandardCharsets.UTF_8);
                ActivityLogger.logInfo("REPORT_EXPORT", "Exported report '" + lastGeneratedReport.getTitle() + "' to " + file.getAbsolutePath());
                showAlert(Alert.AlertType.INFORMATION, "Export Complete", "Report saved to:\n" + file.getAbsolutePath());
            } catch (IOException e) {
                ActivityLogger.logError("REPORT_EXPORT", "Failed to export report", e);
                showAlert(Alert.AlertType.ERROR, "Export Failed", "Could not save report: " + e.getMessage());
            }
        }
    }

    private void updateAnalyticsView(LocalDate start, LocalDate end) {
        Set<Long> scope = resolveEffectiveHotelScope();
        ReportService.AnalyticsSummary summary = reportService.computeAnalytics(start, end, scope);

        lblTotalBookings.setText(String.valueOf(summary.getTotalBookings()));
        lblOccupancyRate.setText(String.format(Locale.US, "%.1f%%", summary.getOccupancyRate()));
        lblActiveGuests.setText(String.valueOf(summary.getActiveGuests()));
        lblEstimatedRevenue.setText(String.format(Locale.US, "€%,.2f", summary.getTotalRevenue()));

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        Map<BookingStatus, Integer> statusMap = summary.getStatusDistribution();

        for (Map.Entry<BookingStatus, Integer> entry : statusMap.entrySet()) {
            if (entry.getValue() > 0) {
                String labelName = formatStatusLabel(entry.getKey());
                pieData.add(new PieChart.Data(labelName + " (" + entry.getValue() + ")", entry.getValue()));
            }
        }

        if (pieData.isEmpty()) {
            pieData.add(new PieChart.Data("No Bookings", 1));
        }
        bookingStatusPieChart.setData(pieData);

        weeklyActivityBarChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Bookings");

        Map<DayOfWeek, Integer> dayMap = summary.getBookingsByDayOfWeek();
        String[] dayLabels = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        DayOfWeek[] dayEnums = {
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
        };

        for (int i = 0; i < dayLabels.length; i++) {
            int count = dayMap.getOrDefault(dayEnums[i], 0);
            series.getData().add(new XYChart.Data<>(dayLabels[i], count));
        }

        weeklyActivityBarChart.getData().add(series);
    }

    private String formatStatusLabel(BookingStatus status) {
        switch (status) {
            case CONFIRMED: return "Confirmed";
            case CHECKED_IN: return "Checked-In";
            case COMPLETED: return "Completed";
            case CANCELLED: return "Cancelled";
            case PENDING: return "Pending";
            default: return status.name();
        }
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
