package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Model.ClientRating;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;
import org.hibernate.Session;

import java.util.Collections;
import java.util.List;

public class ClientRatingDao extends GenericDao<ClientRating, Long> {

    public ClientRatingDao() {
        super(ClientRating.class);
    }

    public List<ClientRating> findByClientId(Long clientId) {
        if (clientId == null) return Collections.emptyList();
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM ClientRating r WHERE r.clientId = :cid", ClientRating.class)
                    .setParameter("cid", clientId)
                    .getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
