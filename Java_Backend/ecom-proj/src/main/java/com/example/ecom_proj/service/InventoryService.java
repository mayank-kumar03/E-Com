package com.example.ecom_proj.service;

import com.example.ecom_proj.domain.Inventory;
import com.example.ecom_proj.dto.CatalogDtos.StockResponse;
import com.example.ecom_proj.exception.ApiException;
import com.example.ecom_proj.exception.ErrorCode;
import com.example.ecom_proj.mapper.CatalogMapper;
import com.example.ecom_proj.repository.InventoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The only place that changes stock. Everything goes through a row lock taken in variant order. */
@Service
public class InventoryService {

    private final InventoryRepository inventory;

    public InventoryService(InventoryRepository inventory) {
        this.inventory = inventory;
    }

    /** Units in stock by variant id, without locking: for display, not a promise. */
    @Transactional(readOnly = true)
    public Map<Long, Integer> availability(Collection<Long> variantIds) {
        return inventory.findAllById(variantIds).stream()
                .collect(Collectors.toMap(Inventory::getVariantId, Inventory::getQuantity));
    }

    /** Takes the units of a new order out of stock, all lines or none. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void take(Map<Long, Integer> quantities) {
        Map<Long, Inventory> locked = lock(quantities.keySet());
        List<Map<String, Object>> shortages = new ArrayList<>();
        quantities.forEach((variantId, quantity) -> {
            Inventory stock = locked.get(variantId);
            if (stock == null || !stock.tryChange(-quantity)) {
                shortages.add(Map.of("variantId", variantId, "requested", quantity,
                        "available", stock == null ? 0 : stock.getQuantity()));
            }
        });
        if (!shortages.isEmpty()) {
            throw new ApiException(ErrorCode.INSUFFICIENT_STOCK, "Some items are no longer available in that quantity",
                    Map.of("shortages", shortages));
        }
    }

    /** Puts the units of a cancelled order back. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void putBack(Map<Long, Integer> quantities) {
        Map<Long, Inventory> locked = lock(quantities.keySet());
        quantities.forEach((variantId, quantity) -> {
            if (!locked.get(variantId).tryChange(quantity)) {
                throw new IllegalStateException("Stock of variant " + variantId + " is out of range");
            }
        });
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void open(Long variantId, int initialStock) {
        inventory.save(new Inventory(variantId, initialStock));
    }

    @Transactional
    public StockResponse adjust(long variantId, int delta) {
        Inventory stock = lock(List.of(variantId)).get(variantId);
        if (stock == null) {
            throw new ApiException(ErrorCode.VARIANT_NOT_FOUND, "Variant not found");
        }
        if (!stock.tryChange(delta)) {
            throw new ApiException(ErrorCode.INSUFFICIENT_STOCK, "Only " + stock.getQuantity() + " in stock");
        }
        return CatalogMapper.toResponse(stock);
    }

    private Map<Long, Inventory> lock(Collection<Long> variantIds) {
        return inventory.lockAll(variantIds).stream()
                .collect(Collectors.toMap(Inventory::getVariantId, Function.identity()));
    }
}
