package com.example.ecom_proj.repository;

import com.example.ecom_proj.domain.Cart;
import com.example.ecom_proj.domain.CartStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {

    @EntityGraph(attributePaths = "items")
    Optional<Cart> findByTokenHashAndStatus(String tokenHash, CartStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.tokenHash = :hash")
    Optional<Cart> lockByTokenHash(@Param("hash") String tokenHash);
}
