package com.shop.apitests.base;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Request bodies and seed-data facts used across the tests. */
public final class TestData {
    private TestData() {}

    // ---- Seed products (id → facts) -------------------------------------------------
    public static final long AURORA_HEADPHONES = 1;   // EGP 6,499.00, stock 25
    public static final long RETRO_CAMERA = 8;        // stock 0 (out of stock)
    public static final long CLASSIC_SNEAKERS = 11;   // EGP 5,999.00, stock 3
    public static final long BOTANICAL_SET = 21;      // EGP 2,749.00, stock 2
    public static final long CERAMIC_MUG = 22;        // EGP   699.00, stock 60
    public static final int SEED_PRODUCT_COUNT = 24;

    // ---- Seed orders -----------------------------------------------------------------
    public static final long JOHN_DELIVERED_ORDER = 1;
    public static final long JOHN_PENDING_ORDER = 2;

    public static final String VALID_ADDRESS = "12 Tahrir Street, Cairo, Egypt";

    /** A valid product body; tests copy it and change one field to hit one rule. */
    public static Map<String, Object> validProduct() {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("name", "Noise Cancelling Earbuds");
        p.put("description", "True wireless earbuds with ANC.");
        p.put("price", 3299.00);
        p.put("stock", 40);
        p.put("category", "Electronics");
        p.put("imageUrl", "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=800");
        p.put("rating", 4.5);
        return p;
    }

    public static Map<String, Object> productWith(String field, Object value) {
        Map<String, Object> p = validProduct();
        if (value == null) p.remove(field); else p.put(field, value);
        return p;
    }

    public static Map<String, Object> register(String fullName, String email, String password) {
        Map<String, Object> m = new HashMap<>();
        m.put("fullName", fullName);
        m.put("email", email);
        m.put("password", password);
        return m;
    }

    public static Map<String, Object> cartItem(long productId, int quantity) {
        return Map.of("productId", productId, "quantity", quantity);
    }

    public static Map<String, Object> order(String paymentMethod, String couponCode) {
        Map<String, Object> m = new HashMap<>();
        m.put("shippingAddress", VALID_ADDRESS);
        m.put("paymentMethod", paymentMethod);
        if (couponCode != null) m.put("couponCode", couponCode);
        return m;
    }

    public static Map<String, Object> order() { return order("CARD", null); }

    public static Map<String, Object> couponCheck(String code, String orderAmount) {
        return Map.of("code", code, "orderAmount", new java.math.BigDecimal(orderAmount));
    }

    /** Admin coupon body: valid from today for 30 days. */
    public static Map<String, Object> newCoupon(String code, String type, Number value, Number minOrder) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("description", "Created by an automated test");
        m.put("discountType", type);
        m.put("discountValue", value);
        m.put("minOrderAmount", minOrder);
        m.put("validFrom", LocalDate.now().toString());
        m.put("expiresAt", LocalDate.now().plusDays(30).toString());
        return m;
    }
}
