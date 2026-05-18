package com.septeo.ulyses.technical.test.repository;

import com.septeo.ulyses.technical.test.entity.Sales;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Sales entity.
 */
@Repository
public interface SalesRepository {

    /**
     * Find all sales.
     *
     * @return a list of all sales
     */
    List<Sales> findAll();

    /**
     * Find a page of sales ordered by id ascending.
     *
     * @param offset the zero-based offset (number of rows to skip)
     * @param limit  the maximum number of rows to return
     * @return the page of sales
     */
    List<Sales> findAll(int offset, int limit);

    /**
     * Count the total number of sales.
     *
     * @return the total number of sales
     */
    long count();

    /**
     * Find a sale by its ID.
     *
     * @param id the ID of the sale to find
     * @return an Optional containing the sale if found, or empty if not found
     */
    Optional<Sales> findById(Long id);

    /**
     * Find all sales for a given brand.
     *
     * @param brandId the ID of the brand
     * @return a list of all sales for the given brand
     */
    List<Sales> findByBrandId(Long brandId);

    /**
     * Find all sales for a given vehicle.
     *
     * @param vehicleId the ID of the vehicle
     * @return a list of all sales for the given vehicle
     */
    List<Sales> findByVehicleId(Long vehicleId);

    /**
     * Find all sales with the vehicle and brand associations eagerly loaded
     * in a single query, avoiding the N+1 problem when callers (e.g. the
     * best-selling calculation) need to read vehicle/brand fields for
     * every sale.
     *
     * @return a list of all sales with vehicle and brand pre-loaded
     */
    List<Sales> findAllWithVehicleAndBrand();
}
