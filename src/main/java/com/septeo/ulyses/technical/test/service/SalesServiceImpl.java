package com.septeo.ulyses.technical.test.service;

import com.septeo.ulyses.technical.test.dto.VehicleSalesCount;
import com.septeo.ulyses.technical.test.entity.Sales;
import com.septeo.ulyses.technical.test.entity.Vehicle;
import com.septeo.ulyses.technical.test.repository.SalesRepository;
import com.septeo.ulyses.technical.test.dto.PageResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementation of the SalesService interface.
 * This class provides the implementation for all sales-related operations.
 */
@Service
@Transactional(readOnly = false)
public class SalesServiceImpl implements SalesService {

    @Autowired
    private SalesRepository salesRepository;

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResponse<Sales> getSales(int page, int pageSize) {
        if (pageSize <= 0) {
            throw new IllegalArgumentException("pageSize must be positive");
        }
        int safePage = Math.max(page, 1);
        int offset = (safePage - 1) * pageSize;

        long total = salesRepository.count();
        List<Sales> content = offset >= total
                ? List.of()
                : salesRepository.findAll(offset, pageSize);

        return PageResponse.of(content, safePage, pageSize, total);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Sales> getSalesById(Long id) {
        return salesRepository.findById(id);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Sales> getSalesByBrandId(Long brandId) {
        return salesRepository.findByBrandId(brandId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Sales> getSalesByVehicleId(Long vehicleId) {
        return salesRepository.findByVehicleId(vehicleId);
    }

    /**
     * {@inheritDoc}
     *
     * <p>The README requires retrieving all sales (no SQL ORDER BY / LIMIT)
     * and forbids built-in sort utilities. We aggregate counts in a single
     * pass over the sales and delegate the top-K selection to
     * {@link BestSellingVehicleRanker}.
     */
    @Override
    public List<VehicleSalesCount> getBestSellingVehicles(LocalDate startDate, LocalDate endDate, int topK) {
        List<Sales> allSales = salesRepository.findAllWithVehicleAndBrand();
        Map<Long, Long> countsByVehicle = new HashMap<>();
        Map<Long, Vehicle> vehicleById = new HashMap<>();

        for (Sales sale : allSales) {
            LocalDate saleDate = sale.getSaleDate();
            if (startDate != null && saleDate.isBefore(startDate)) continue;
            if (endDate != null && saleDate.isAfter(endDate)) continue;

            Vehicle vehicle = sale.getVehicle();
            Long vehicleId = vehicle.getId();
            countsByVehicle.merge(vehicleId, 1L, Long::sum);
            vehicleById.putIfAbsent(vehicleId, vehicle);
        }

        return BestSellingVehicleRanker.rank(countsByVehicle, vehicleById, topK);
    }
}
