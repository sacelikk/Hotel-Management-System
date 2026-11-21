package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Model.Booking;
import org.apache.maven.archetypes.hotelflow.Model.BookingStatus;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;
import org.hibernate.Session;

import java.util.Collections;
import java.util.List;

public class BookingDao extends GenericDao<Booking, Long> {

    public BookingDao() {
        super(Booking.class);
    }

    public List<Booking> findActiveBookings() {
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM Booking b WHERE b.status != :cancelled", Booking.class)
                    .setParameter("cancelled", BookingStatus.CANCELLED)
                    .getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public List<Booking> findByClientId(Long clientId) {
        if (clientId == null) return Collections.emptyList();
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM Booking b WHERE b.clientId = :cid", Booking.class)
                    .setParameter("cid", clientId)
                    .getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
