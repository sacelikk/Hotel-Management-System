package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Model.ServiceUsage;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;
import org.hibernate.Session;

import java.util.Collections;
import java.util.List;

public class ServiceUsageDao extends GenericDao<ServiceUsage, Long> {

    public ServiceUsageDao() {
        super(ServiceUsage.class);
    }

    public List<ServiceUsage> findByClientId(Long clientId) {
        if (clientId == null) return Collections.emptyList();
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM ServiceUsage u WHERE u.clientId = :cid", ServiceUsage.class)
                    .setParameter("cid", clientId)
                    .getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
