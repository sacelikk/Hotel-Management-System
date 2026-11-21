package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Model.CheckIn;
import org.apache.maven.archetypes.hotelflow.Model.CheckInStatus;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;
import org.hibernate.Session;

import java.util.Collections;
import java.util.List;

public class CheckInDao extends GenericDao<CheckIn, Long> {

    public CheckInDao() {
        super(CheckIn.class);
    }

    public CheckIn findByBookingId(Long bookingId) {
        if (bookingId == null) return null;
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM CheckIn c WHERE c.bookingId = :bid", CheckIn.class)
                    .setParameter("bid", bookingId)
                    .uniqueResult();
        } catch (Exception e) {
            return null;
        }
    }

    public List<CheckIn> findActiveCheckIns() {
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM CheckIn c WHERE c.status = :st", CheckIn.class)
                    .setParameter("st", CheckInStatus.CHECKED_IN)
                    .getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
