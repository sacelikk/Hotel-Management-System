package org.apache.maven.archetypes.hotelflow;

import org.apache.maven.archetypes.hotelflow.Model.*;
import org.apache.maven.archetypes.hotelflow.Service.ReportService;
import org.apache.maven.archetypes.hotelflow.Util.DataStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("FR-14, FR-19, FR-22: Client/Room Ratings & Expiring Notifications Tests")
class RatingsAndNotificationsTest {

    private DataStore dataStore;
    private ReportService reportService;

    @BeforeEach
    void setUp() {
        dataStore = DataStore.getInstance();
        dataStore.resetToDefault();
        reportService = new ReportService(dataStore);
    }

    @Test
    @DisplayName("FR-14: Client rating records valid 1-5 score, rejects invalid scores")
    void testClientRatingValidation() {
        // Valid score 5
        ClientRating cr1 = dataStore.addClientRating(101L, 1L, 5, "Polite and tidy");
        assertNotNull(cr1);
        assertEquals(5, cr1.getScore());
        assertTrue(cr1.validateScore());

        // Valid score 1
        ClientRating cr2 = dataStore.addClientRating(101L, 1L, 1, "Unresponsive to room checks");
        assertNotNull(cr2);
        assertEquals(1, cr2.getScore());

        // Invalid scores (< 1 or > 5) must be rejected
        assertNull(dataStore.addClientRating(101L, 1L, 0, "Too low"));
        assertNull(dataStore.addClientRating(101L, 1L, 6, "Too high"));
        assertNull(dataStore.addClientRating(101L, 1L, -2, "Negative"));
    }

    @Test
    @DisplayName("Business Rule: Client's risk status is not determined solely by their rating")
    void testRatingIndependentOfRiskStatus() {
        Client client = dataStore.findClientById(101L);
        assertNotNull(client);
        assertFalse(client.isRisky(), "Client 101 is initially clean");

        // Staff rates client with 1 star
        dataStore.addClientRating(101L, 1L, 1, "Disrespectful conduct");

        // The client must NOT automatically become risky
        assertFalse(client.isRisky(), "Low star rating alone must not change risk status per business rules");

        // Even with 5-star rating, a flagged client remains risky
        Client riskyClient = dataStore.findClientById(103L);
        assertNotNull(riskyClient);
        assertTrue(riskyClient.isRisky());
        dataStore.addClientRating(103L, 1L, 5, "Paid everything on departure");
        assertTrue(riskyClient.isRisky(), "High star rating must not automatically clear blacklisted risk status");
    }

    @Test
    @DisplayName("FR-19: Room rating computes average score and links to room report")
    void testRoomRatingAndReport() {
        Room r201 = dataStore.findRoomById(201L);
        assertNotNull(r201);

        RoomRating rr = dataStore.addRoomRating(201L, 4, "Good hygiene and clean linens");
        assertNotNull(rr);
        assertEquals(4, rr.getScore());

        double avg = dataStore.getRoomAverageRating(201L);
        assertTrue(avg > 0);

        Report report = reportService.generateRoomOccupancyReport(LocalDate.now().minusDays(1), LocalDate.now().plusDays(2));
        assertNotNull(report);
        assertTrue(report.getContent().contains("Room Quality Ratings & Inventory Status"));
        assertTrue(report.getContent().contains("Room #201"));
    }

    @Test
    @DisplayName("FR-22: Expiring reservation notification detects stays approaching checkout")
    void testExpiringReservationNotification() {
        // Sample b1 ends in 3 days; b3 ends in 1 day (checkout due tomorrow)
        List<Booking> expiring = dataStore.getExpiringBookings(2);
        assertFalse(expiring.isEmpty(), "Bookings ending within 2 days must be detected");

        dataStore.refreshExpiringNotifications();
        List<Notification> notifs = dataStore.getNotifications();
        assertFalse(notifs.isEmpty(), "Notifications must be generated for expiring bookings");

        Notification notif = notifs.get(0);
        assertEquals(NotificationType.EXPIRING_RESERVATION, notif.getType());
        assertFalse(notif.isRead());

        // Mark as read
        notif.markAsRead();
        assertTrue(notif.isRead());
    }
}
