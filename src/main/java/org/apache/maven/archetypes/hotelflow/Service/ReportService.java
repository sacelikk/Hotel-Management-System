package org.apache.maven.archetypes.hotelflow.Service;

import org.apache.maven.archetypes.hotelflow.Model.*;
import org.apache.maven.archetypes.hotelflow.Util.ActivityLogger;
import org.apache.maven.archetypes.hotelflow.Util.DataStore;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * FR-13, FR-16, FR-17, FR-18, FR-19, FR-20, FR-21:
 * Reporting and Analytics Service with Role-Based Report Access & Hotel Scoping.
 */
public class ReportService {

    public enum ReportType {
        ROOM_OCCUPANCY("Room Occupancy & Quality Report (FR-19 / FR-20)"),
        CLIENT_HISTORY("Client History & Ratings Report (FR-16)"),
        RECEPTIONIST_ACTIVITY("Receptionist Performance Report (FR-17)"),
        CHECK_IN_LOG("Check-In Operations Report (FR-18)"),
        SEASONAL_SERVICES("Seasonal Services & Usage Report (FR-13)");

        private final String displayName;

        ReportType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final DataStore dataStore;

    public ReportService() {
        this(DataStore.getInstance());
    }

    public ReportService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    /**
     * DTO containing aggregated metrics for dashboard reports and charts.
     */
    public static class AnalyticsSummary {
        private final int totalBookings;
        private final int confirmedCount;
        private final int checkedInCount;
        private final int completedCount;
        private final int cancelledCount;
        private final int pendingCount;
        private final int activeGuests;
        private final int totalRooms;
        private final double occupancyRate;
        private final double totalRevenue;
        private final Map<DayOfWeek, Integer> bookingsByDayOfWeek;
        private final Map<BookingStatus, Integer> statusDistribution;

        public AnalyticsSummary(int totalBookings, int confirmedCount, int checkedInCount,
                                int completedCount, int cancelledCount, int pendingCount,
                                int activeGuests, int totalRooms, double occupancyRate,
                                double totalRevenue, Map<DayOfWeek, Integer> bookingsByDayOfWeek,
                                Map<BookingStatus, Integer> statusDistribution) {
            this.totalBookings = totalBookings;
            this.confirmedCount = confirmedCount;
            this.checkedInCount = checkedInCount;
            this.completedCount = completedCount;
            this.cancelledCount = cancelledCount;
            this.pendingCount = pendingCount;
            this.activeGuests = activeGuests;
            this.totalRooms = totalRooms;
            this.occupancyRate = occupancyRate;
            this.totalRevenue = totalRevenue;
            this.bookingsByDayOfWeek = bookingsByDayOfWeek;
            this.statusDistribution = statusDistribution;
        }

        public int getTotalBookings() { return totalBookings; }
        public int getConfirmedCount() { return confirmedCount; }
        public int getCheckedInCount() { return checkedInCount; }
        public int getCompletedCount() { return completedCount; }
        public int getCancelledCount() { return cancelledCount; }
        public int getPendingCount() { return pendingCount; }
        public int getActiveGuests() { return activeGuests; }
        public int getTotalRooms() { return totalRooms; }
        public double getOccupancyRate() { return occupancyRate; }
        public double getTotalRevenue() { return totalRevenue; }
        public Map<DayOfWeek, Integer> getBookingsByDayOfWeek() { return bookingsByDayOfWeek; }
        public Map<BookingStatus, Integer> getStatusDistribution() { return statusDistribution; }
    }

    // ==========================================
    // FR-21: Role-Based Report Access & Scoping
    // ==========================================

    /**
     * Returns the set of hotel IDs accessible to the given user, or null for unrestricted Administrator access.
     */
    public Set<Long> getAccessibleHotelIds(User user) {
        if (user == null || user.getRole() == Role.ADMINISTRATOR) {
            return null; // Unrestricted
        }
        switch (user.getRole()) {
            case OWNER:
                return dataStore.getHotels().stream()
                        .filter(h -> h.getOwnerId() != null && h.getOwnerId().equals(user.getUserId()))
                        .map(Hotel::getHotelId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
            case MANAGER:
            case RECEPTIONIST:
                if (user.getHotelId() != null) {
                    return Collections.singleton(user.getHotelId());
                }
                return Collections.emptySet();
            default:
                return Collections.emptySet();
        }
    }

    /**
     * FR-21: Checks whether a user role is permitted to access the requested report type.
     */
    public boolean canAccessReportType(User user, ReportType type) {
        if (user == null || type == null || user.getRole() == null) {
            return false;
        }
        if (user.getRole() == Role.RECEPTIONIST) {
            return type == ReportType.ROOM_OCCUPANCY;
        }
        return true; // Administrator, Owner, Manager
    }

    public List<ReportType> getAllowedReportTypes(User user) {
        return Arrays.stream(ReportType.values())
                .filter(t -> canAccessReportType(user, t))
                .collect(Collectors.toList());
    }

    /**
     * FR-21: Generates a report strictly enforcing role-based authorization and hotel scoping.
     */
    public Report generateReportForUser(User user, ReportType type, LocalDate start, LocalDate end, Long specificHotelId) {
        if (!canAccessReportType(user, type)) {
            ActivityLogger.logWarning("REPORT_DENIED", "User '" + (user != null ? user.getUsername() : "null")
                    + "' denied access to report type " + type);
            throw new SecurityException("Access denied: Role " + (user != null ? user.getRole() : "UNKNOWN")
                    + " is not authorized to generate " + type.getDisplayName());
        }

        Set<Long> allowed = getAccessibleHotelIds(user);
        Set<Long> effectiveScope = allowed;
        if (specificHotelId != null) {
            if (allowed != null && !allowed.contains(specificHotelId)) {
                ActivityLogger.logWarning("REPORT_DENIED", "User '" + user.getUsername()
                        + "' attempted to access unauthorized hotel #" + specificHotelId);
                throw new SecurityException("Access denied: You do not have permission to access reports for Hotel #" + specificHotelId);
            }
            effectiveScope = Collections.singleton(specificHotelId);
        }

        Report report;
        switch (type) {
            case ROOM_OCCUPANCY:
                report = generateRoomOccupancyReport(start, end, effectiveScope);
                break;
            case CLIENT_HISTORY:
                report = generateClientReport(start, end, effectiveScope);
                break;
            case RECEPTIONIST_ACTIVITY:
                report = generateReceptionistReport(start, end, effectiveScope);
                break;
            case CHECK_IN_LOG:
                report = generateCheckInReport(start, end, effectiveScope);
                break;
            case SEASONAL_SERVICES:
                report = generateSeasonalServicesReport(effectiveScope);
                break;
            default:
                throw new IllegalArgumentException("Unsupported report type: " + type);
        }

        ActivityLogger.logInfo("REPORT_GENERATE", "Generated " + type.name() + " for period " + start + " to " + end);
        return report;
    }

    private boolean isHotelInScope(Long hotelId, Set<Long> allowedHotelIds) {
        if (allowedHotelIds == null) return true;
        return hotelId != null && allowedHotelIds.contains(hotelId);
    }

    private Long resolveHotelIdForRoom(Long roomId) {
        if (roomId == null) return null;
        Room r = dataStore.findRoomById(roomId);
        return r != null ? r.getHotelId() : null;
    }

    private String resolveHotelName(Long hotelId) {
        if (hotelId == null) return "Unassigned Hotel";
        Hotel h = dataStore.findHotelById(hotelId);
        return h != null ? h.getName() : "Hotel #" + hotelId;
    }

    // ==========================================
    // Analytics Summary
    // ==========================================

    public AnalyticsSummary computeAnalytics(LocalDate startDate, LocalDate endDate) {
        return computeAnalytics(startDate, endDate, null);
    }

    public AnalyticsSummary computeAnalytics(LocalDate startDate, LocalDate endDate, Set<Long> allowedHotelIds) {
        if (startDate == null) startDate = LocalDate.now().minusDays(7);
        if (endDate == null) endDate = LocalDate.now().plusDays(7);

        final LocalDate rangeStart = startDate;
        final LocalDate rangeEnd = endDate;

        List<Booking> overlappingBookings = dataStore.getBookings().stream()
                .filter(b -> b.getStartDate() != null && b.getEndDate() != null)
                .filter(b -> !b.getStartDate().isAfter(rangeEnd) && !b.getEndDate().isBefore(rangeStart))
                .filter(b -> isHotelInScope(resolveHotelIdForRoom(b.getRoomId()), allowedHotelIds))
                .collect(Collectors.toList());

        int totalBookings = overlappingBookings.size();

        Map<BookingStatus, Integer> statusMap = new HashMap<>();
        for (BookingStatus s : BookingStatus.values()) {
            statusMap.put(s, 0);
        }

        Map<DayOfWeek, Integer> dayMap = new LinkedHashMap<>();
        for (DayOfWeek d : DayOfWeek.values()) {
            dayMap.put(d, 0);
        }

        double revenue = 0.0;

        for (Booking b : overlappingBookings) {
            BookingStatus status = b.getStatus() != null ? b.getStatus() : BookingStatus.CONFIRMED;
            statusMap.put(status, statusMap.getOrDefault(status, 0) + 1);

            if (b.getStartDate() != null) {
                DayOfWeek dow = b.getStartDate().getDayOfWeek();
                dayMap.put(dow, dayMap.getOrDefault(dow, 0) + 1);
            }

            if (status != BookingStatus.CANCELLED) {
                double nightlyRate = getNightlyRateForBooking(b);
                long nights = ChronoUnit.DAYS.between(b.getStartDate(), b.getEndDate());
                if (nights <= 0) nights = 1;
                revenue += (nights * nightlyRate);
            }
        }

        int activeGuests = (int) dataStore.getCheckIns().stream()
                .filter(c -> c.getStatus() == CheckInStatus.CHECKED_IN)
                .filter(c -> {
                    Booking b = dataStore.findBookingById(c.getBookingId());
                    return b != null && isHotelInScope(resolveHotelIdForRoom(b.getRoomId()), allowedHotelIds);
                })
                .count();

        int totalRooms = (int) dataStore.getRooms().stream()
                .filter(r -> isHotelInScope(r.getHotelId(), allowedHotelIds))
                .count();
        if (totalRooms == 0 && allowedHotelIds == null) totalRooms = 30;
        double occupancyRate = totalRooms > 0 ? Math.min(100.0, ((double) activeGuests / totalRooms) * 100.0) : 0.0;

        return new AnalyticsSummary(
                totalBookings,
                statusMap.getOrDefault(BookingStatus.CONFIRMED, 0),
                statusMap.getOrDefault(BookingStatus.CHECKED_IN, 0),
                statusMap.getOrDefault(BookingStatus.COMPLETED, 0),
                statusMap.getOrDefault(BookingStatus.CANCELLED, 0),
                statusMap.getOrDefault(BookingStatus.PENDING, 0),
                activeGuests,
                totalRooms,
                occupancyRate,
                revenue,
                dayMap,
                statusMap
        );
    }

    private double getNightlyRateForBooking(Booking booking) {
        if (booking.getRoomId() != null) {
            Room room = dataStore.findRoomById(booking.getRoomId());
            if (room != null && room.getRoomCategory() != null && room.getRoomCategory().getBasePrice() > 0) {
                return room.getRoomCategory().getBasePrice();
            }
        }

        if (booking.getBookingType() == BookingType.VIP) {
            return 140.0;
        } else if (booking.getBookingType() == BookingType.CORPORATE) {
            return 110.0;
        }
        return 85.0;
    }

    // ==========================================
    // FR-19 & FR-20: Room Occupancy & Quality Report
    // ==========================================

    public Report generateRoomOccupancyReport(LocalDate start, LocalDate end) {
        return generateRoomOccupancyReport(start, end, null);
    }

    public Report generateRoomOccupancyReport(LocalDate start, LocalDate end, Set<Long> allowedHotelIds) {
        AnalyticsSummary summary = computeAnalytics(start, end, allowedHotelIds);
        StringBuilder sb = new StringBuilder();
        sb.append("=== ROOM OCCUPANCY & QUALITY REPORT (FR-19 / FR-20) ===\n");
        sb.append("Period: ").append(start).append(" to ").append(end).append("\n");
        sb.append("Total Hotel Rooms: ").append(summary.getTotalRooms()).append("\n");
        sb.append("Active In-House Guests: ").append(summary.getActiveGuests()).append("\n");
        sb.append(String.format(Locale.US, "Current Occupancy Rate: %.1f%%\n", summary.getOccupancyRate()));
        sb.append("Total Active/Confirmed Bookings in Period: ")
                .append(summary.getConfirmedCount() + summary.getCheckedInCount()).append("\n\n");

        sb.append("--- Room Quality Ratings & Inventory Status (FR-19) ---\n");
        List<Room> scopedRooms = dataStore.getRooms().stream()
                .filter(r -> isHotelInScope(r.getHotelId(), allowedHotelIds))
                .collect(Collectors.toList());

        if (scopedRooms.isEmpty()) {
            sb.append("No rooms found in the selected hotel scope.\n");
        } else {
            for (Room r : scopedRooms) {
                double rAvg = dataStore.getRoomAverageRating(r.getRoomId());
                String rRatingStr = rAvg > 0 ? String.format(Locale.US, "★ %.1f / 5.0", rAvg) : "Not Rated";
                long usageCount = dataStore.getBookings().stream()
                        .filter(b -> b.getRoomId() != null && b.getRoomId().equals(r.getRoomId()))
                        .filter(b -> b.getStatus() != BookingStatus.CANCELLED)
                        .count();
                sb.append(String.format(Locale.US, "• Room #%s (%s | %s): %s | Bookings: %d | Status: %s\n",
                        r.getRoomNumber(),
                        r.getRoomCategory() != null ? r.getRoomCategory().getName() : "Standard",
                        resolveHotelName(r.getHotelId()),
                        rRatingStr,
                        usageCount,
                        r.getRoomStatus()));
            }
        }

        return new Report(System.currentTimeMillis(), "Room Occupancy Report (" + start + " - " + end + ")", sb.toString());
    }

    // ==========================================
    // FR-16: Client Report
    // ==========================================

    public Report generateClientReport(LocalDate start, LocalDate end) {
        return generateClientReport(start, end, null);
    }

    public Report generateClientReport(LocalDate start, LocalDate end, Set<Long> allowedHotelIds) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== CLIENT & GUEST REPORT (FR-16) ===\n");
        sb.append("Period: ").append(start).append(" to ").append(end).append("\n\n");

        for (Client c : dataStore.getClients()) {
            List<Booking> clientBookings = dataStore.getBookings().stream()
                    .filter(b -> b.getClientId() != null && b.getClientId().equals(c.getClientId()))
                    .filter(b -> isHotelInScope(resolveHotelIdForRoom(b.getRoomId()), allowedHotelIds))
                    .collect(Collectors.toList());

            if (allowedHotelIds != null && clientBookings.isEmpty()) {
                continue;
            }

            sb.append("Client #").append(c.getClientId()).append(": ").append(c.getFullName()).append("\n");
            sb.append("  Email: ").append(c.getEmail()).append(" | Phone: ").append(c.getPhone()).append("\n");
            sb.append("  Risky Status: ").append(c.isRisky() ? "YES (" + c.getRiskReason() + ")" : "NO (Clean)").append("\n");

            double avgScore = dataStore.getClientAverageRating(c.getClientId());
            if (avgScore > 0) {
                sb.append(String.format(Locale.US, "  Guest Rating: ★ %.1f / 5.0\n", avgScore));
            } else {
                sb.append("  Guest Rating: Not Rated\n");
            }

            sb.append("  Total Bookings: ").append(clientBookings.size()).append("\n");

            // Explicitly list hotels stayed/reserved by this client (I. Hotel: Hotel and services used)
            Set<String> hotelsUsed = clientBookings.stream()
                    .map(b -> resolveHotelIdForRoom(b.getRoomId()))
                    .filter(Objects::nonNull)
                    .map(this::resolveHotelName)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            sb.append("  Hotels Used: ").append(hotelsUsed.isEmpty() ? "None" : String.join(", ", hotelsUsed)).append("\n");

            List<ServiceUsage> clientUsages = dataStore.getServiceUsages().stream()
                    .filter(u -> u.getClientId() != null && u.getClientId().equals(c.getClientId()))
                    .filter(u -> {
                        Service s = dataStore.findServiceById(u.getServiceId());
                        return s == null || isHotelInScope(s.getHotelId(), allowedHotelIds);
                    })
                    .collect(Collectors.toList());
            if (!clientUsages.isEmpty()) {
                sb.append("  Additional Services Used:\n");
                for (ServiceUsage u : clientUsages) {
                    Service s = dataStore.findServiceById(u.getServiceId());
                    String sName = s != null ? s.getName() : "Service #" + u.getServiceId();
                    sb.append("    - ").append(sName).append(" (x").append(u.getQuantity()).append(", Total: ").append(u.getFormattedTotalPrice()).append(")\n");
                }
            } else {
                sb.append("  Additional Services Used: None\n");
            }
            sb.append("\n");
        }

        return new Report(System.currentTimeMillis(), "Client History Report", sb.toString());
    }

    // ==========================================
    // FR-17: Receptionist Performance Report
    // ==========================================

    public Report generateReceptionistReport(LocalDate start, LocalDate end) {
        return generateReceptionistReport(start, end, null);
    }

    public Report generateReceptionistReport(LocalDate start, LocalDate end, Set<Long> allowedHotelIds) {
        if (start == null) start = LocalDate.now().minusMonths(1);
        if (end == null) end = LocalDate.now().plusMonths(1);
        final LocalDate rangeStart = start;
        final LocalDate rangeEnd = end;

        StringBuilder sb = new StringBuilder();
        sb.append("=== RECEPTIONIST ACTIVITY REPORT (FR-17) ===\n");
        sb.append("Period: ").append(rangeStart).append(" to ").append(rangeEnd).append("\n\n");

        List<User> receptionists = dataStore.getUsers().stream()
                .filter(u -> u.getRole() == Role.RECEPTIONIST)
                .filter(u -> isHotelInScope(u.getHotelId(), allowedHotelIds))
                .collect(Collectors.toList());

        if (receptionists.isEmpty()) {
            sb.append("No receptionists found in the selected hotel scope.\n");
        } else {
            int grandTotalBookings = 0;
            for (User rec : receptionists) {
                List<Booking> recBookings = dataStore.getBookings().stream()
                        .filter(b -> b.getReceptionistId() != null && b.getReceptionistId().equals(rec.getUserId()))
                        .filter(b -> b.getStartDate() != null && b.getEndDate() != null
                                && !b.getStartDate().isAfter(rangeEnd) && !b.getEndDate().isBefore(rangeStart))
                        .collect(Collectors.toList());

                long activeOrDone = recBookings.stream().filter(b -> b.getStatus() != BookingStatus.CANCELLED).count();
                long cancelled = recBookings.stream().filter(b -> b.getStatus() == BookingStatus.CANCELLED).count();
                grandTotalBookings += recBookings.size();

                sb.append(String.format(Locale.US, "• %s (@%s) | Hotel: %s | Status: %s\n",
                        rec.getFullName(), rec.getUsername(), resolveHotelName(rec.getHotelId()),
                        rec.isActive() ? "ACTIVE" : "DISABLED"));
                sb.append(String.format(Locale.US, "   Reservations Created: %d (Active/Completed: %d, Cancelled: %d)\n\n",
                        recBookings.size(), activeOrDone, cancelled));
            }
            sb.append("Total Reservations Across Listed Receptionists: ").append(grandTotalBookings).append("\n");
        }

        return new Report(System.currentTimeMillis(), "Receptionist Report (" + rangeStart + " - " + rangeEnd + ")", sb.toString());
    }

    // ==========================================
    // FR-18: Check-In Operations Report
    // ==========================================

    public Report generateCheckInReport(LocalDate start, LocalDate end) {
        return generateCheckInReport(start, end, null);
    }

    public Report generateCheckInReport(LocalDate start, LocalDate end, Set<Long> allowedHotelIds) {
        if (start == null) start = LocalDate.now().minusMonths(1);
        if (end == null) end = LocalDate.now().plusMonths(1);
        final LocalDate rangeStart = start;
        final LocalDate rangeEnd = end;

        StringBuilder sb = new StringBuilder();
        sb.append("=== CHECK-IN OPERATIONS REPORT (FR-18) ===\n");
        sb.append("Period: ").append(rangeStart).append(" to ").append(rangeEnd).append("\n\n");

        List<CheckIn> scopedCheckIns = dataStore.getCheckIns().stream()
                .filter(c -> {
                    if (c.getActualCheckInTime() != null) {
                        LocalDate d = c.getActualCheckInTime().toLocalDate();
                        if (d.isBefore(rangeStart) || d.isAfter(rangeEnd)) {
                            return false;
                        }
                    }
                    Booking b = dataStore.findBookingById(c.getBookingId());
                    return b == null || isHotelInScope(resolveHotelIdForRoom(b.getRoomId()), allowedHotelIds);
                })
                .collect(Collectors.toList());

        if (scopedCheckIns.isEmpty()) {
            sb.append("No check-in records found in the selected period and scope.\n");
        } else {
            for (CheckIn ci : scopedCheckIns) {
                Booking b = dataStore.findBookingById(ci.getBookingId());
                Client client = b != null ? dataStore.findClientById(b.getClientId()) : null;
                Room room = b != null ? dataStore.findRoomById(b.getRoomId()) : null;
                String hotelName = room != null ? resolveHotelName(room.getHotelId()) : "Unknown Hotel";

                String inTime = ci.getActualCheckInTime() != null ? ci.getActualCheckInTime().format(DT_FMT) : "-";
                String outTime = ci.getActualCheckOutTime() != null ? ci.getActualCheckOutTime().format(DT_FMT) : "In-House";

                sb.append(String.format(Locale.US, "• Check-In #%d | Status: %s | Hotel: %s\n",
                        ci.getCheckInId(), ci.getStatus(), hotelName));
                sb.append(String.format(Locale.US, "   Booking: %s | Guest: %s | Room: #%s\n",
                        b != null ? b.getBookingNumber() : "#" + ci.getBookingId(),
                        client != null ? client.getFullName() : "Unknown Guest",
                        room != null ? room.getRoomNumber() : (b != null ? String.valueOf(b.getRoomId()) : "-")));
                String formText = (ci.getFormContent() != null && !ci.getFormContent().isBlank())
                        ? ci.getFormContent()
                        : "ID Verified | Guest Registration Form Signed";
                sb.append(String.format(Locale.US, "   Arrival: %s | Departure: %s\n", inTime, outTime));
                sb.append(String.format(Locale.US, "   Form Content: %s\n\n", formText));
            }
            sb.append("Total Check-In Records: ").append(scopedCheckIns.size()).append("\n");
        }

        return new Report(System.currentTimeMillis(), "Check-In Report (" + rangeStart + " - " + rangeEnd + ")", sb.toString());
    }

    // ==========================================
    // FR-13 & Acceptance Criteria 8: Seasonal Services Report
    // ==========================================

    public Report generateSeasonalServicesReport() {
        return generateSeasonalServicesReport(null);
    }

    public Report generateSeasonalServicesReport(Set<Long> allowedHotelIds) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== SEASONAL ADDITIONAL SERVICES REPORT (FR-13) ===\n");
        sb.append("Active Current Season: ").append(Season.getCurrentSeason().getDisplayName()).append("\n\n");

        sb.append("--- Service Catalog & Usage Statistics ---\n");
        List<Service> scopedServices = dataStore.getServices().stream()
                .filter(s -> isHotelInScope(s.getHotelId(), allowedHotelIds))
                .collect(Collectors.toList());

        Set<Long> scopedServiceIds = scopedServices.stream()
                .map(Service::getServiceId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        for (Service s : scopedServices) {
            int uses = dataStore.getServiceUsages().stream()
                    .filter(u -> u.getServiceId() != null && u.getServiceId().equals(s.getServiceId()))
                    .mapToInt(ServiceUsage::getQuantity)
                    .sum();

            sb.append(String.format(Locale.US, "• %s [%s]\n", s.getName(), s.getSeason().getDisplayName()));
            sb.append(String.format(Locale.US, "   Price: %s | In-Season Now: %s | Times Consumed: %d\n",
                    s.getFormattedPrice(), s.isAvailableNow() ? "YES" : "NO (Out of Season)", uses));
        }

        double totalRevenue = dataStore.getServiceUsages().stream()
                .filter(u -> allowedHotelIds == null || (u.getServiceId() != null && scopedServiceIds.contains(u.getServiceId())))
                .map(ServiceUsage::getTotalPrice)
                .filter(Objects::nonNull)
                .mapToDouble(p -> p.doubleValue())
                .sum();

        sb.append(String.format(Locale.US, "\nTotal Additional Service Revenue: €%.2f\n", totalRevenue));
        return new Report(System.currentTimeMillis(), "Seasonal Services & Usage Report", sb.toString());
    }
}
