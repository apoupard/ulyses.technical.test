package com.septeo.ulyses.technical.test.service;

import com.septeo.ulyses.technical.test.dto.VehicleSalesCount;
import com.septeo.ulyses.technical.test.entity.Sales;
import com.septeo.ulyses.technical.test.dto.PageResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Service interface for Sales operations.
 */
public interface SalesService {

    /**
     * Get a paginated slice of sales.
     *
     * @param page     the 1-based page number; values below 1 are clamped to 1
     * @param pageSize the number of items per page
     * @return the page of sales
     */
    PageResponse<Sales> getSales(int page, int pageSize);

    /**
     * Get a sale by its ID.
     *
     * @param id the ID of the sale to find
     * @return an Optional containing the sale if found, or empty if not found
     */
    Optional<Sales> getSalesById(Long id);

    /**
     * Get all sales for a given brand.
     *
     * @param brandId the ID of the brand
     * @return a list of all sales for the given brand
     */
    List<Sales> getSalesByBrandId(Long brandId);

    /**
     * Get all sales for a given vehicle.
     *
     * @param vehicleId the ID of the vehicle
     * @return a list of all sales for the given vehicle
     */
    List<Sales> getSalesByVehicleId(Long vehicleId);

    /**
     * Get the top-K best-selling vehicles, optionally restricted to a date
     * range (both bounds inclusive).
     *
     * @param startDate the inclusive lower bound, or {@code null} for no lower bound
     * @param endDate   the inclusive upper bound, or {@code null} for no upper bound
     * @param topK      the number of vehicles to return
     * @return the top-K best-selling vehicles in descending order of sales count
     */
    List<VehicleSalesCount> getBestSellingVehicles(LocalDate startDate, LocalDate endDate, int topK);
}
