package com.example.ecom_proj.repository;

import com.example.ecom_proj.domain.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    List<ProductVariant> findByProductIdInOrderById(Collection<Long> productIds);

    @Query("select v from ProductVariant v join fetch v.product where v.id in :ids")
    List<ProductVariant> findAllWithProduct(@Param("ids") Collection<Long> ids);

    @Query("select v from ProductVariant v join fetch v.product p where v.id = :id and p.deletedAt is null")
    Optional<ProductVariant> findLiveById(@Param("id") Long id);

    boolean existsBySku(String sku);
}
