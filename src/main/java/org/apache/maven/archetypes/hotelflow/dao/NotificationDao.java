package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Model.Notification;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;
import org.hibernate.Session;

import java.util.Collections;
import java.util.List;

public class NotificationDao extends GenericDao<Notification, Long> {

    public NotificationDao() {
        super(Notification.class);
    }

    public List<Notification> findUnread() {
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM Notification n WHERE n.isRead = false", Notification.class).getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
