package com.septeo.ulyses.technical.test.repository;

import com.septeo.ulyses.technical.test.entity.Sales;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Implementation of the SalesRepository interface.
 * This class provides the implementation for all sales-related operations.
 */
@Repository
public class SalesRepositoryImpl implements SalesRepository {

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Sales> findAll() {
        String stringQuery = "SELECT s FROM Sales s";
        Query query = entityManager.createQuery(stringQuery);
        return query.getResultList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Sales> findAll(int offset, int limit) {
        return entityManager
                .createQuery("SELECT s FROM Sales s ORDER BY s.id ASC", Sales.class)
                .setFirstResult(offset)
                .setMaxResults(limit)
                .getResultList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long count() {
        return entityManager
                .createQuery("SELECT COUNT(s) FROM Sales s", Long.class)
                .getSingleResult();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Sales> findById(Long id) {
        String stringQuery = "SELECT s FROM Sales s WHERE s.id = :id";
        Query query = entityManager.createQuery(stringQuery);
        query.setParameter("id", id);

        try {
            return Optional.of((Sales) query.getSingleResult());
        } catch (NoResultException e) {
            return Optional.empty();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Sales> findByBrandId(Long brandId) {
        return entityManager
                .createQuery("SELECT s FROM Sales s WHERE s.brand.id = :brandId", Sales.class)
                .setParameter("brandId", brandId)
                .getResultList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Sales> findByVehicleId(Long vehicleId) {
        return entityManager
                .createQuery("SELECT s FROM Sales s WHERE s.vehicle.id = :vehicleId", Sales.class)
                .setParameter("vehicleId", vehicleId)
                .getResultList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Sales> findAllWithVehicleAndBrand() {
        return entityManager
                .createQuery(
                        "SELECT s FROM Sales s "
                                + "JOIN FETCH s.brand "
                                + "JOIN FETCH s.vehicle v "
                                + "JOIN FETCH v.brand",
                        Sales.class)
                .getResultList();
    }
}
