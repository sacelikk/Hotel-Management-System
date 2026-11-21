package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Model.Client;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;
import org.hibernate.Session;

import java.util.Collections;
import java.util.List;

public class ClientDao extends GenericDao<Client, Long> {

    public ClientDao() {
        super(Client.class);
    }

    public List<Client> findRiskyClients() {
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM Client c WHERE c.isRisky = true", Client.class).getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
