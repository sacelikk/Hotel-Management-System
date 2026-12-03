package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Util.ActivityLogger;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * NFR-03 & NFR-05: Generic Data Access Object handling database transactions,
 * constraints and operations for all entities.
 */
public class GenericDao<T, ID extends Serializable> {

    private final Class<T> entityClass;

    public GenericDao(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    public T save(T entity) {
        Transaction tx = null;
        try (Session session = HibernateUtil.openSession()) {
            tx = session.beginTransaction();
            session.persist(entity);
            tx.commit();
            return entity;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            ActivityLogger.logError("DAO_SAVE", "Failed to persist " + entityClass.getSimpleName(), e);
            throw new RuntimeException("Database persist error for " + entityClass.getSimpleName(), e);
        }
    }

    public T update(T entity) {
        Transaction tx = null;
        try (Session session = HibernateUtil.openSession()) {
            tx = session.beginTransaction();
            T merged = session.merge(entity);
            tx.commit();
            return merged;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            ActivityLogger.logError("DAO_UPDATE", "Failed to update " + entityClass.getSimpleName(), e);
            throw new RuntimeException("Database update error for " + entityClass.getSimpleName(), e);
        }
    }

    public void delete(T entity) {
        Transaction tx = null;
        try (Session session = HibernateUtil.openSession()) {
            tx = session.beginTransaction();
            session.remove(session.contains(entity) ? entity : session.merge(entity));
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            ActivityLogger.logError("DAO_DELETE", "Failed to delete " + entityClass.getSimpleName(), e);
            throw new RuntimeException("Database delete error for " + entityClass.getSimpleName(), e);
        }
    }

    public T findById(ID id) {
        try (Session session = HibernateUtil.openSession()) {
            return session.get(entityClass, id);
        } catch (Exception e) {
            System.err.println("[DAO Error] Failed to find " + entityClass.getSimpleName() + " by ID " + id + ": " + e.getMessage());
            return null;
        }
    }

    public List<T> findAll() {
        try (Session session = HibernateUtil.openSession()) {
            String hql = "FROM " + entityClass.getSimpleName();
            return session.createQuery(hql, entityClass).getResultList();
        } catch (Exception e) {
            System.err.println("[DAO Error] Failed to list all " + entityClass.getSimpleName() + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }

    public long count() {
        try (Session session = HibernateUtil.openSession()) {
            String hql = "SELECT COUNT(e) FROM " + entityClass.getSimpleName() + " e";
            Long cnt = session.createQuery(hql, Long.class).uniqueResult();
            return cnt != null ? cnt : 0L;
        } catch (Exception e) {
            return 0L;
        }
    }
}
