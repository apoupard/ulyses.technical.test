package com.septeo.ulyses.technical.test.service;

import com.septeo.ulyses.technical.test.cache.TtlCache;
import com.septeo.ulyses.technical.test.entity.Brand;
import com.septeo.ulyses.technical.test.repository.BrandRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * Implementation of the BrandService interface.
 * Read methods are served from a TTL cache as required by the README;
 * mutations invalidate the affected entries.
 */
@Service
@Transactional(readOnly = false)
public class BrandServiceImpl implements BrandService {

    private static final String LIST_KEY = "all";

    private final BrandRepository brandRepository;
    private final TtlCache<Long, Optional<Brand>> byIdCache;
    private final TtlCache<String, List<Brand>> listCache;

    public BrandServiceImpl(BrandRepository brandRepository,
                            @Value("${app.cache.brand.ttl-seconds:60}") long ttlSeconds) {
        this.brandRepository = brandRepository;
        Duration ttl = Duration.ofSeconds(ttlSeconds);
        this.byIdCache = new TtlCache<>(ttl);
        this.listCache = new TtlCache<>(ttl);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public List<Brand> getAllBrands() {
        return listCache.get(LIST_KEY, brandRepository::findAll);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<Brand> getBrandById(Long id) {
        return byIdCache.get(id, () -> brandRepository.findById(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Brand saveBrand(Brand brand) {
        Brand saved = brandRepository.save(brand);
        invalidateCaches(saved.getId());
        return saved;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deleteBrand(Long id) {
        brandRepository.deleteById(id);
        invalidateCaches(id);
    }

    private void invalidateCaches(Long id) {
        listCache.invalidateAll();
        if (id != null) {
            byIdCache.invalidate(id);
        }
    }
}
