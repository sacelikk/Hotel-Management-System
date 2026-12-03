package org.apache.maven.archetypes.hotelflow;

import org.apache.maven.archetypes.hotelflow.Model.*;
import org.apache.maven.archetypes.hotelflow.Service.ReportService;
import org.apache.maven.archetypes.hotelflow.Util.ActivityLogger;
import org.apache.maven.archetypes.hotelflow.Util.DataStore;
import org.apache.maven.archetypes.hotelflow.dao.BookingDao;
import org.apache.maven.archetypes.hotelflow.dao.ClientDao;
import org.apache.maven.archetypes.hotelflow.dao.UserDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("FR-17, FR-18, FR-21, FR-23, FR-24: Role-Scoped Reports, Activity Logging & End-to-End Persistence Tests")
class ReportsAccessAndLoggingTest {

    private DataStore dataStore;
    private ReportService reportService;

    @BeforeEach
    void setUp() {
        dataStore = DataStore.getInstance();
        dataStore.resetToDefault();
        reportService = new ReportService(dataStore);
    }

    @Test
    @DisplayName("FR-17: Receptionist report aggregates reservations created per receptionist")
    void testReceptionistReport() {
        Report report = reportService.generateReceptionistReport(
                LocalDate.now().minusDays(10),
                LocalDate.now().plusDays(10)
        );

        assertNotNull(report);
        assertTrue(report.getContent().contains("RECEPTIONIST ACTIVITY REPORT (FR-17)"));
        assertTrue(report.getContent().contains("Maria Petrova"), "Should list receptionist Maria Petrova");
        assertTrue(report.getContent().contains("Reservations Created: 3"), "Receptionist #4 created 3 sample bookings");
    }

    @Test
    @DisplayName("FR-18: Check-In report lists arrival timestamps, statuses, hotel, guest, and room")
    void testCheckInReport() {
        Report report = reportService.generateCheckInReport(
                LocalDate.now().minusDays(10),
                LocalDate.now().plusDays(10)
        );

        assertNotNull(report);
        assertTrue(report.getContent().contains("CHECK-IN OPERATIONS REPORT (FR-18)"));
        assertTrue(report.getContent().contains("Grand Varna Palace"), "Should resolve hotel name");
        assertTrue(report.getContent().contains("Sophia Rossi"), "Should include checked-in guest");
        assertTrue(report.getContent().contains("BK-2026-003"), "Should include booking reference");
        assertTrue(report.getContent().contains("CHECKED_IN"), "Should include check-in status");
        assertTrue(report.getContent().contains("Form Content:"), "Should include check-in form content");

        // Also verify Client Report explicitly includes Hotels Used
        Report clientReport = reportService.generateClientReport(
                LocalDate.now().minusDays(10),
                LocalDate.now().plusDays(10)
        );
        assertTrue(clientReport.getContent().contains("Hotels Used:"), "Client report must list hotels used");
        assertTrue(clientReport.getContent().contains("Grand Varna Palace"), "Client report must resolve stayed hotel name");
    }

    @Test
    @DisplayName("FR-21: Receptionist is restricted to Room Occupancy reports only")
    void testReceptionistReportRestriction() {
        User receptionist = dataStore.findUserByUsername("receptionist");
        assertNotNull(receptionist);

        assertTrue(reportService.canAccessReportType(receptionist, ReportService.ReportType.ROOM_OCCUPANCY));
        assertFalse(reportService.canAccessReportType(receptionist, ReportService.ReportType.CLIENT_HISTORY));
        assertFalse(reportService.canAccessReportType(receptionist, ReportService.ReportType.RECEPTIONIST_ACTIVITY));

        // Allowed report succeeds
        Report allowed = reportService.generateReportForUser(
                receptionist, ReportService.ReportType.ROOM_OCCUPANCY,
                LocalDate.now().minusDays(5), LocalDate.now().plusDays(5), null);
        assertNotNull(allowed);

        // Restricted report throws SecurityException
        assertThrows(SecurityException.class, () ->
                reportService.generateReportForUser(
                        receptionist, ReportService.ReportType.RECEPTIONIST_ACTIVITY,
                        LocalDate.now().minusDays(5), LocalDate.now().plusDays(5), null));
    }

    @Test
    @DisplayName("FR-21: Manager and Owner hotel scopes strictly isolate report access")
    void testManagerAndOwnerHotelScoping() {
        User manager = dataStore.findUserByUsername("manager"); // assigned to Hotel 1
        User owner = dataStore.findUserByUsername("owner");     // owns Hotels 1 & 2

        Set<Long> managerHotels = reportService.getAccessibleHotelIds(manager);
        assertEquals(Set.of(1L), managerHotels, "Manager may access only their assigned hotel");

        // Manager cannot request Hotel 2 report
        assertThrows(SecurityException.class, () ->
                reportService.generateReportForUser(
                        manager, ReportService.ReportType.ROOM_OCCUPANCY,
                        LocalDate.now().minusDays(5), LocalDate.now().plusDays(5), 2L));

        // Owner owns Hotel 1 and Hotel 2
        Set<Long> ownerHotels = reportService.getAccessibleHotelIds(owner);
        assertTrue(ownerHotels.contains(1L) && ownerHotels.contains(2L));

        // Another owner's hotel must NOT be accessible
        Hotel otherOwnerHotel = new Hotel(99L, 999L, null, "External Rival Hotel", "Burgas", "111", "rival@hotel.bg");
        dataStore.addHotel(otherOwnerHotel);

        assertThrows(SecurityException.class, () ->
                reportService.generateReportForUser(
                        owner, ReportService.ReportType.ROOM_OCCUPANCY,
                        LocalDate.now().minusDays(5), LocalDate.now().plusDays(5), 99L));
    }

    @Test
    @DisplayName("FR-23: ActivityLogger records timestamped operations to memory and log file")
    void testActivityLogger() throws Exception {
        String marker = "AUDIT_TEST_" + System.currentTimeMillis();
        ActivityLogger.logInfo("UNIT_TEST", marker);

        List<String> recent = ActivityLogger.getRecentLogs();
        assertTrue(recent.stream().anyMatch(line -> line.contains(marker) && line.contains("[INFO]")),
                "ActivityLogger must record event in audit buffer");

        Path logFile = ActivityLogger.getLogFilePath();
        assertNotNull(logFile, "Log file path should be initialized");
        assertTrue(Files.exists(logFile), "Persistent log file logs/hotelflow.log must exist");
    }

    @Test
    @DisplayName("FR-24 & NFR-01: DataStore persists UI creations, updates, cancellations, and hashes passwords")
    void testDataStoreEndToEndDbPersistence() {
        // Reload DataStore in live persistence mode (backed by Hibernate)
        dataStore.loadData();
        assertTrue(dataStore.isPersistenceEnabled(), "Persistence must be active after loadData()");

        // 1. Add user with plain password -> must be hashed and persisted to DB
        String uniqueUser = "ui_rec_" + System.currentTimeMillis();
        User newUser = new User(null, uniqueUser, "secretPass!", "UI Receptionist", "ui@hotelflow.bg", Role.RECEPTIONIST, 1L);
        dataStore.addUser(newUser);
        assertNotNull(newUser.getUserId(), "DB should assign generated userId");
        assertTrue(newUser.getPasswordHash().contains(":"), "Password must be salted SHA-256 hash");

        User dbUser = new UserDao().findById(newUser.getUserId());
        assertNotNull(dbUser, "User must be persisted in database");
        assertTrue(dbUser.authenticate("secretPass!"));

        // 2. Add client and update risky status -> must persist to DB
        Client client = new Client(null, "UI Persistent Guest", "persist@guest.com", "+359 88 0001122", "Varna");
        dataStore.addClient(client);
        assertNotNull(client.getClientId());

        client.markAsRisky("Test persistence flag");
        dataStore.updateClient(client);

        Client dbClient = new ClientDao().findById(client.getClientId());
        assertNotNull(dbClient);
        assertTrue(dbClient.isRisky(), "Updated risky status must persist to DB");
        assertEquals("Test persistence flag", dbClient.getRiskReason());

        // 3. Add booking and cancel it -> cancellation must persist to DB
        Long validRoomId = dataStore.getRooms().get(0).getRoomId();
        Booking booking = new Booking(null, null, client.getClientId(), validRoomId, newUser.getUserId(),
                BookingType.STANDARD, CancellationType.FREE, LocalDate.now().plusDays(20), LocalDate.now().plusDays(23));
        dataStore.addBooking(booking);
        assertNotNull(booking.getBookingId());
        assertNotNull(booking.getBookingNumber());

        dataStore.cancelBooking(booking, CancellationType.PARTIAL_REFUND);

        Booking dbBooking = new BookingDao().findById(booking.getBookingId());
        assertNotNull(dbBooking);
        assertEquals(BookingStatus.CANCELLED, dbBooking.getStatus(), "Cancelled status must persist to DB");
        assertEquals(CancellationType.PARTIAL_REFUND, dbBooking.getCancellationType());
    }
}
