package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Model.RoomRating;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;
import org.hibernate.Session;

import java.util.Collections;
import java.util.List;

public class RoomRatingDao extends GenericDao<RoomRating, Long> {

    public RoomRatingDao() {
        super(RoomRating.class);
    }

    public List<RoomRating> findByRoomId(Long roomId) {
        if (roomId == null) return Collections.emptyList();
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM RoomRating r WHERE r.roomId = :rid", RoomRating.class)
                    .setParameter("rid", roomId)
                    .getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
