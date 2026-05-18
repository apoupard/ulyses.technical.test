package com.septeo.ulyses.technical.test.service;

import com.septeo.ulyses.technical.test.dto.VehicleSalesCount;
import com.septeo.ulyses.technical.test.entity.Brand;
import com.septeo.ulyses.technical.test.entity.Vehicle;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link BestSellingVehicleRanker}.
 *
 * <p>The ranker is the README-mandated piece: it selects top-K without any
 * JDK sort utility. These tests pin the contract — descending order, tie
 * break, capacity limit, and a brute-force oracle on a larger random input.
 */
class BestSellingVehicleRankerTest {

    @Test
    void rejectsZeroTopK() {
        assertThatThrownBy(() -> BestSellingVehicleRanker.rank(Map.of(), Map.of(), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNegativeTopK() {
        assertThatThrownBy(() -> BestSellingVehicleRanker.rank(Map.of(), Map.of(), -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void emptyInputReturnsEmptyList() {
        assertThat(BestSellingVehicleRanker.rank(Map.of(), Map.of(), 5)).isEmpty();
    }

    @Test
    void singleVehicleReturnsListOfOne() {
        Map<Long, Long> counts = Map.of(1L, 3L);
        Map<Long, Vehicle> vehicles = Map.of(1L, vehicle(1L, "Clio", "Renault"));

        List<VehicleSalesCount> result = BestSellingVehicleRanker.rank(counts, vehicles, 5);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().vehicle().getId()).isEqualTo(1L);
        assertThat(result.getFirst().vehicle().getModel()).isEqualTo("Clio");
        assertThat(result.getFirst().brand().getName()).isEqualTo("Renault");
        assertThat(result.getFirst().salesCount()).isEqualTo(3L);
    }

    @Test
    void fewerVehiclesThanTopKReturnsAllInDescendingOrder() {
        Map<Long, Long> counts = Map.of(
                1L, 3L,
                2L, 7L,
                3L, 5L
        );
        Map<Long, Vehicle> vehicles = Map.of(
                1L, vehicle(1L, "A", "X"),
                2L, vehicle(2L, "B", "X"),
                3L, vehicle(3L, "C", "X"));

        List<VehicleSalesCount> result = BestSellingVehicleRanker.rank(counts, vehicles, 5);

        assertThat(result).hasSize(3);
        assertThat(result).extracting(VehicleSalesCount::salesCount)
                .containsExactly(7L, 5L, 3L);
    }

    @Test
    void exactlyTopKReturnsAllInDescendingOrder() {
        Map<Long, Long> counts = Map.of(
                1L, 10L,
                2L, 20L,
                3L, 30L
        );
        Map<Long, Vehicle> vehicles = Map.of(
                1L, vehicle(1L, "A", "X"),
                2L, vehicle(2L, "B", "X"),
                3L, vehicle(3L, "C", "X"));

        List<VehicleSalesCount> result = BestSellingVehicleRanker.rank(counts, vehicles, 3);

        assertThat(result).extracting(v -> v.vehicle().getId()).containsExactly(3L, 2L, 1L);
        assertThat(result).extracting(VehicleSalesCount::salesCount).containsExactly(30L, 20L, 10L);
    }

    @Test
    void moreVehiclesThanTopKKeepsHighestCounts() {
        Map<Long, Long> counts = Map.of(
                1L, 5L,
                2L, 50L,
                3L, 30L,
                4L, 70L,
                5L, 10L,
                6L, 90L,
                7L, 20L,
                8L, 60L
        );
        Map<Long, Vehicle> vehicles = vehiclesFor(counts);

        List<VehicleSalesCount> result = BestSellingVehicleRanker.rank(counts, vehicles, 5);

        assertThat(result).extracting(v -> v.vehicle().getId())
                .containsExactly(6L, 4L, 8L, 2L, 3L);
        assertThat(result).extracting(VehicleSalesCount::salesCount)
                .containsExactly(90L, 70L, 60L, 50L, 30L);
    }

    @Test
    void tiesAreBrokenByHigherVehicleId() {
        // All four counts equal: capacity=2 must keep the two with the higher ids.
        Map<Long, Long> counts = Map.of(
                1L, 5L,
                2L, 5L,
                3L, 5L,
                4L, 5L
        );
        Map<Long, Vehicle> vehicles = vehiclesFor(counts);

        List<VehicleSalesCount> result = BestSellingVehicleRanker.rank(counts, vehicles, 2);

        assertThat(result).extracting(v -> v.vehicle().getId()).containsExactly(4L, 3L);
    }

    @Test
    void includesFullVehicleAndBrandEntities() {
        Brand brand = new Brand();
        brand.setId(7L);
        brand.setName("Renault");
        brand.setDescription("French");

        Vehicle vehicle = new Vehicle();
        vehicle.setId(42L);
        vehicle.setModel("Clio");
        vehicle.setYear("2022");
        vehicle.setColor("Red");
        vehicle.setBrand(brand);

        List<VehicleSalesCount> result = BestSellingVehicleRanker.rank(
                Map.of(42L, 99L), Map.of(42L, vehicle), 5);

        assertThat(result).hasSize(1);
        VehicleSalesCount only = result.get(0);
        assertThat(only.vehicle()).isSameAs(vehicle);
        assertThat(only.brand()).isSameAs(brand);
        assertThat(only.salesCount()).isEqualTo(99L);
    }

    @Test
    void matchesBruteForceOracleOnLargeRandomInput() {
        Random rng = new Random(7);
        Map<Long, Long> counts = new HashMap<>();
        for (long id = 1; id <= 1_000; id++) {
            counts.put(id, (long) rng.nextInt(1_000_000));
        }
        Map<Long, Vehicle> vehicles = vehiclesFor(counts);

        List<Long> expected = counts.entrySet().stream()
                .sorted((a, b) -> {
                    int byCount = Long.compare(b.getValue(), a.getValue());
                    return byCount != 0 ? byCount : Long.compare(b.getKey(), a.getKey());
                })
                .limit(5)
                .map(Map.Entry::getKey)
                .toList();

        List<VehicleSalesCount> result = BestSellingVehicleRanker.rank(counts, vehicles, 5);

        assertThat(result).extracting(v -> v.vehicle().getId()).containsExactlyElementsOf(expected);
    }

    private static Map<Long, Vehicle> vehiclesFor(Map<Long, Long> counts) {
        Map<Long, Vehicle> vehicles = new HashMap<>();
        counts.keySet().forEach(id -> vehicles.put(id, vehicle(id, "V" + id, "B")));
        return vehicles;
    }

    private static Vehicle vehicle(long id, String model, String brandName) {
        Brand brand = new Brand();
        brand.setId(id);
        brand.setName(brandName);
        Vehicle vehicle = new Vehicle();
        vehicle.setId(id);
        vehicle.setModel(model);
        vehicle.setBrand(brand);
        return vehicle;
    }
}
