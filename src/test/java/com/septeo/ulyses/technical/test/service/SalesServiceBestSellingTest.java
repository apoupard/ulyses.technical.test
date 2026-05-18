package com.septeo.ulyses.technical.test.service;

import com.septeo.ulyses.technical.test.dto.VehicleSalesCount;
import com.septeo.ulyses.technical.test.entity.Brand;
import com.septeo.ulyses.technical.test.entity.Sales;
import com.septeo.ulyses.technical.test.entity.Vehicle;
import com.septeo.ulyses.technical.test.repository.SalesRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Verifies the best-selling top-5 endpoint against the README rules:
 * <ul>
 *   <li>retrieves all sales (the production code calls findAll);</li>
 *   <li>returns at most 5 vehicles, in descending sales-count order;</li>
 *   <li>respects the optional date window (both bounds inclusive);</li>
 *   <li>scales correctly to a large dataset (correctness oracle).</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class SalesServiceBestSellingTest {

    @Mock
    private SalesRepository salesRepository;

    @InjectMocks
    private SalesServiceImpl service;

    @Test
    void returnsTopFiveInDescendingOrderOfSalesCount() {
        // vehicleId -> number of sales we'll emit
        Map<Long, Integer> plan = Map.of(
                1L, 5,
                2L, 50,
                3L, 30,
                4L, 70,
                5L, 10,
                6L, 90,
                7L, 20,
                8L, 60);

        when(salesRepository.findAllWithVehicleAndBrand()).thenReturn(buildSales(plan, LocalDate.of(2025, 1, 1)));

        List<VehicleSalesCount> top = service.getBestSellingVehicles(null, null, 5);

        assertThat(top).hasSize(5);
        assertThat(top).extracting(v -> v.vehicle().getId())
                .containsExactly(6L, 4L, 8L, 2L, 3L);
        assertThat(top).extracting(VehicleSalesCount::salesCount)
                .containsExactly(90L, 70L, 60L, 50L, 30L);
    }

    @Test
    void emptySalesReturnsEmptyList() {
        when(salesRepository.findAllWithVehicleAndBrand()).thenReturn(List.of());

        assertThat(service.getBestSellingVehicles(null, null, 5)).isEmpty();
    }

    @Test
    void returnsFewerThanFiveWhenInputHasFewerVehicles() {
        when(salesRepository.findAllWithVehicleAndBrand()).thenReturn(buildSales(
                Map.of(1L, 3, 2L, 7),
                LocalDate.of(2025, 1, 1)));

        List<VehicleSalesCount> top = service.getBestSellingVehicles(null, null, 5);

        assertThat(top).hasSize(2);
        assertThat(top.get(0).vehicle().getId()).isEqualTo(2L);
        assertThat(top.get(0).salesCount()).isEqualTo(7L);
        assertThat(top.get(1).vehicle().getId()).isEqualTo(1L);
        assertThat(top.get(1).salesCount()).isEqualTo(3L);
    }

    @Test
    void startDateExcludesOlderSales() {
        // 5 sales for vehicle 1 on Jan 1, 2 sales on Jan 10
        List<Sales> sales = new ArrayList<>();
        sales.addAll(makeSalesFor(1L, 5, LocalDate.of(2025, 1, 1)));
        sales.addAll(makeSalesFor(1L, 2, LocalDate.of(2025, 1, 10)));
        when(salesRepository.findAllWithVehicleAndBrand()).thenReturn(sales);

        List<VehicleSalesCount> top = service.getBestSellingVehicles(
                LocalDate.of(2025, 1, 5), null, 5);

        assertThat(top).hasSize(1);
        assertThat(top.getFirst().salesCount()).isEqualTo(2L);
    }

    @Test
    void endDateExcludesNewerSales() {
        List<Sales> sales = new ArrayList<>();
        sales.addAll(makeSalesFor(1L, 5, LocalDate.of(2025, 1, 1)));
        sales.addAll(makeSalesFor(1L, 2, LocalDate.of(2025, 1, 10)));
        when(salesRepository.findAllWithVehicleAndBrand()).thenReturn(sales);

        List<VehicleSalesCount> top = service.getBestSellingVehicles(
                null, LocalDate.of(2025, 1, 5), 5);

        assertThat(top).hasSize(1);
        assertThat(top.getFirst().salesCount()).isEqualTo(5L);
    }

    @Test
    void dateRangeBoundsAreInclusive() {
        LocalDate inside = LocalDate.of(2025, 1, 5);
        LocalDate before = LocalDate.of(2025, 1, 4);
        LocalDate after = LocalDate.of(2025, 1, 6);

        List<Sales> sales = new ArrayList<>();
        sales.addAll(makeSalesFor(1L, 3, before));
        sales.addAll(makeSalesFor(1L, 4, inside));
        sales.addAll(makeSalesFor(1L, 5, after));
        when(salesRepository.findAllWithVehicleAndBrand()).thenReturn(sales);

        List<VehicleSalesCount> top = service.getBestSellingVehicles(inside, inside, 5);

        assertThat(top).hasSize(1);
        assertThat(top.getFirst().salesCount()).isEqualTo(4L);
    }

    @Test
    void resultExposesBrandAndModel() {
        when(salesRepository.findAllWithVehicleAndBrand()).thenReturn(makeSalesFor(42L, 1, LocalDate.of(2025, 2, 1)));

        VehicleSalesCount only = service.getBestSellingVehicles(null, null, 5).getFirst();

        assertThat(only.vehicle().getId()).isEqualTo(42L);
        assertThat(only.vehicle().getModel()).isEqualTo("Model-42");
        assertThat(only.brand().getName()).isEqualTo("Brand-42");
    }

    @Test
    void scalesToManySalesWithDeterministicResult() {
        // 100k sales distributed across 1k vehicles with a fixed seed.
        final int totalSales = 100_000;
        final int distinctVehicles = 1_000;
        Random rng = new Random(123);

        Map<Long, Integer> plan = new HashMap<>();
        for (int i = 0; i < totalSales; i++) {
            long vehicleId = 1L + rng.nextInt(distinctVehicles);
            plan.merge(vehicleId, 1, Integer::sum);
        }
        when(salesRepository.findAllWithVehicleAndBrand()).thenReturn(buildSales(plan, LocalDate.of(2025, 1, 1)));

        List<VehicleSalesCount> top = service.getBestSellingVehicles(null, null, 5);

        // Oracle: pick the 5 largest counts via the plan directly.
        List<Long> expectedTop = plan.entrySet().stream()
                .sorted((a, b) -> {
                    int byCount = b.getValue().compareTo(a.getValue());
                    return byCount != 0 ? byCount : b.getKey().compareTo(a.getKey());
                })
                .limit(5)
                .map(Map.Entry::getKey)
                .toList();

        assertThat(top).extracting(v -> v.vehicle().getId())
                .containsExactlyElementsOf(expectedTop);
    }

    // ------------------------------------------------------------------------

    private static List<Sales> buildSales(Map<Long, Integer> plan, LocalDate date) {
        List<Sales> out = new ArrayList<>();
        plan.forEach((vehicleId, count) -> out.addAll(makeSalesFor(vehicleId, count, date)));
        return out;
    }

    private static List<Sales> makeSalesFor(long vehicleId, int count, LocalDate date) {
        Brand brand = new Brand();
        brand.setId(vehicleId);
        brand.setName("Brand-" + vehicleId);

        Vehicle vehicle = new Vehicle();
        vehicle.setId(vehicleId);
        vehicle.setModel("Model-" + vehicleId);
        vehicle.setBrand(brand);

        List<Sales> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Sales s = new Sales();
            s.setBrand(brand);
            s.setVehicle(vehicle);
            s.setSaleDate(date);
            s.setPrice(BigDecimal.ZERO);
            out.add(s);
        }
        return out;
    }
}
