package com.septeo.ulyses.technical.test.dto;

import com.septeo.ulyses.technical.test.entity.Brand;
import com.septeo.ulyses.technical.test.entity.Vehicle;

/**
 * Aggregated sales count for a vehicle, returned by the best-selling endpoint.
 */
public record VehicleSalesCount(
        Vehicle vehicle,
        Brand brand,
        long salesCount
) {}
