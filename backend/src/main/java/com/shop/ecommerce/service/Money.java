package com.shop.ecommerce.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** All money values are rounded to 2 decimals, half-up. */
public final class Money {
    private Money() {}
    public static BigDecimal of(BigDecimal v) { return v.setScale(2, RoundingMode.HALF_UP); }
    public static BigDecimal of(String v) { return of(new BigDecimal(v)); }
}
