package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Model.Room;
import org.apache.maven.archetypes.hotelflow.Model.RoomStatus;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;
import org.hibernate.Session;

import java.util.Collections;
import java.util.List;

public class RoomDao extends GenericDao<Room, Long> {

    public RoomDao() {
        super(Room.class);
    }

    public List<Room> findByHotelId(Long hotelId) {
        if (hotelId == null) return Collections.emptyList();
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM Room r WHERE r.hotelId = :hid", Room.class)
                    .setParameter("hid", hotelId)
                    .getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public List<Room> findByStatus(RoomStatus status) {
        if (status == null) return Collections.emptyList();
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM Room r WHERE r.roomStatus = :st", Room.class)
                    .setParameter("st", status)
                    .getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
