package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Model.Role;
import org.apache.maven.archetypes.hotelflow.Model.User;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;
import org.hibernate.Session;

import java.util.Collections;
import java.util.List;

public class UserDao extends GenericDao<User, Long> {

    public UserDao() {
        super(User.class);
    }

    public User findByUsername(String username) {
        if (username == null) return null;
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM User u WHERE LOWER(u.username) = LOWER(:uname)", User.class)
                    .setParameter("uname", username.trim())
                    .uniqueResult();
        } catch (Exception e) {
            System.err.println("[UserDao] Error finding by username: " + e.getMessage());
            return null;
        }
    }

    public List<User> findByRole(Role role) {
        if (role == null) return Collections.emptyList();
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM User u WHERE u.role = :role", User.class)
                    .setParameter("role", role)
                    .getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
