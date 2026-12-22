package com.example.ecom_proj.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneyTest {

    @Test
    void roundsHalfUpToTheDecimalsOfTheCurrency() {
        assertEquals("10.01", Money.of("10.005", "USD").amount().toPlainString());
        assertEquals("11", Money.of("10.5", "JPY").amount().toPlainString());
        assertEquals("1.235", Money.of("1.2345", "KWD").amount().toPlainString());
    }

    @Test
    void equalAmountsAreEqualWhateverTheirScale() {
        assertEquals(Money.of("850", "USD"), Money.of("850.0000", "USD"));
    }

    @Test
    void addingTenCentsTenTimesIsExactlyOneDollar() {
        Money sum = Money.zero("USD");
        for (int i = 0; i < 10; i++) {
            sum = sum.plus(Money.of("0.10", "USD"));
        }
        assertEquals(Money.of("1.00", "USD"), sum);
    }

    @Test
    void multipliesAPriceByAQuantity() {
        assertEquals(Money.of("2999.97", "USD"), Money.of("999.99", "USD").times(3));
    }

    @Test
    void refusesToMixCurrencies() {
        Money dollars = Money.of("1", "USD");
        Money rupees = Money.of("1", "INR");
        assertThrows(IllegalArgumentException.class, () -> dollars.plus(rupees));
    }
}
