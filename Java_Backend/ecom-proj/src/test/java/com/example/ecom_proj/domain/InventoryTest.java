package com.example.ecom_proj.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryTest {

    @Test
    void canBeSoldOutButNotOversold() {
        Inventory stock = new Inventory(1L, 5);
        assertTrue(stock.tryChange(-5));
        assertFalse(stock.tryChange(-1));
        assertEquals(0, stock.getQuantity());
    }

    @Test
    void refusesToOverflow() {
        Inventory stock = new Inventory(1L, 5);
        assertFalse(stock.tryChange(Integer.MAX_VALUE));
        assertEquals(5, stock.getQuantity());
    }
}
