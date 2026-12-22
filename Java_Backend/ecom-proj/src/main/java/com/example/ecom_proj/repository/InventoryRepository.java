package com.example.ecom_proj.repository;

import com.example.ecom_proj.domain.Inventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    /**
     * Row locks in variant order ({@code SELECT ... FOR NO KEY UPDATE}, Hibernate's write lock on PostgreSQL), so two orders sharing products wait for each other
     * instead of deadlocking. Do not read the same rows without the lock earlier in the transaction:
     * Hibernate would hand back the stale copy.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventory i where i.variantId in :variantIds order by i.variantId")
    List<Inventory> lockAll(@Param("variantIds") Collection<Long> variantIds);
}
