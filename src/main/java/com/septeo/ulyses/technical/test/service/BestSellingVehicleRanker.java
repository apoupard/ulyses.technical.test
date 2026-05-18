package com.septeo.ulyses.technical.test.service;

import com.septeo.ulyses.technical.test.dto.VehicleSalesCount;
import com.septeo.ulyses.technical.test.entity.Vehicle;
import com.septeo.ulyses.technical.test.sort.TopKMinHeap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Selects the top-K best-selling vehicles from per-vehicle sales counts.
 *
 * <p>The README forbids SQL-level sorting, {@code Collections.sort()} and any
 * built-in sort utility, so the selection is driven by our custom
 * {@link TopKMinHeap}: aggregation + heap insertion runs in O(N log K) and
 * the descending list is materialised by draining the heap back-to-front.
 */
public final class BestSellingVehicleRanker {

    private BestSellingVehicleRanker() {
    }

    /**
     * Return the top-K vehicles by sales count, in descending order. Ties on
     * count are broken by vehicle id (smaller id is treated as smaller by
     * the underlying heap, so when counts tie the higher-id vehicles win).
     *
     * @param countsByVehicle aggregated sales count keyed by vehicle id
     * @param vehicleById     resolver from vehicle id to the Vehicle entity
     * @param topK            number of vehicles to return (must be positive)
     * @return the top-K vehicles in descending sales-count order
     */
    public static List<VehicleSalesCount> rank(
            Map<Long, Long> countsByVehicle,
            Map<Long, Vehicle> vehicleById,
            int topK) {
        if (topK <= 0) {
            throw new IllegalArgumentException("topK must be positive");
        }

        TopKMinHeap<Vehicle> heap = new TopKMinHeap<>(
                topK, Comparator.comparingLong(Vehicle::getId));
        countsByVehicle.forEach(
                (vehicleId, count) -> heap.offer(vehicleById.get(vehicleId), count));

        int n = heap.size();
        List<VehicleSalesCount> result = new ArrayList<>(Collections.nCopies(n, null));
        for (int i = n - 1; i >= 0; i--) {
            TopKMinHeap.Entry<Vehicle> entry = heap.pollMin();
            Vehicle vehicle = entry.item();
            result.set(i, new VehicleSalesCount(vehicle, vehicle.getBrand(), entry.count()));
        }
        return result;
    }
}
