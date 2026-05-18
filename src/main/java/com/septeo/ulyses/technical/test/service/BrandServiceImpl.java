package com.septeo.ulyses.technical.test.service;

import com.septeo.ulyses.technical.test.entity.Brand;
import com.septeo.ulyses.technical.test.repository.BrandRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Implementation of the BrandService interface.
 * Read methods are cached as required by the README via Spring's
 * {@code @Cacheable} abstraction; mutations evict the affected entries.
 */
@Service
@Transactional(readOnly = false)
public class BrandServiceImpl implements BrandService {

    static final String LIST_CACHE = "brands.list";
    static final String BY_ID_CACHE = "brands.byId";
    private static final String LIST_KEY = "'all'";

    private final BrandRepository brandRepository;

    public BrandServiceImpl(BrandRepository brandRepository) {
        this.brandRepository = brandRepository;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = LIST_CACHE, key = LIST_KEY, sync = true)
    public List<Brand> getAllBrands() {
        return brandRepository.findAll();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = BY_ID_CACHE, key = "#id", sync = true)
    public Optional<Brand> getBrandById(Long id) {
        return brandRepository.findById(id);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Caching(evict = {
            @CacheEvict(value = BY_ID_CACHE, key = "#brand.id", condition = "#brand.id != null"),
            @CacheEvict(value = LIST_CACHE, allEntries = true)
    })
    public Brand saveBrand(Brand brand) {
        return brandRepository.save(brand);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Caching(evict = {
            @CacheEvict(value = BY_ID_CACHE, key = "#id"),
            @CacheEvict(value = LIST_CACHE, allEntries = true)
    })
    public void deleteBrand(Long id) {
        brandRepository.deleteById(id);
    }
}
