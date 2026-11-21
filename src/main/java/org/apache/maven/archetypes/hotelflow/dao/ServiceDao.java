package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Model.Season;
import org.apache.maven.archetypes.hotelflow.Model.Service;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;
import org.hibernate.Session;

import java.util.Collections;
import java.util.List;

public class ServiceDao extends GenericDao<Service, Long> {

    public ServiceDao() {
        super(Service.class);
    }

    public List<Service> findAvailableForSeason(Season season) {
        try (Session session = HibernateUtil.openSession()) {
            return session.createQuery("FROM Service s WHERE s.active = true AND (s.season = :allYear OR s.season = :s)", Service.class)
                    .setParameter("allYear", Season.ALL_YEAR)
                    .setParameter("s", season)
                    .getResultList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
