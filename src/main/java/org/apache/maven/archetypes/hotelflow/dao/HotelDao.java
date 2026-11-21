package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Model.Hotel;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;
import org.hibernate.Session;

import java.util.Collections;
import java.util.List;

public class HotelDao extends GenericDao<Hotel, Long> {

    public HotelDao() {
        super(Hotel.class);
    }

    public List<Hotel> findByOwnerId(Long ownerId) {
        if (ownerId == null) return Collections.emptyList();
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM Hotel h WHERE h.ownerId = :oid", Hotel.class)
                    .setParameter("oid", ownerId)
                    .getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
