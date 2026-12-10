package com.shop.ecommerce.config;

import com.shop.ecommerce.entity.*;
import com.shop.ecommerce.repository.*;
import com.shop.ecommerce.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Loads the sample data on first start (empty database) and can wipe + reload it on demand
 * (POST /api/test/reset) so every automated test run starts from the same known state.
 */
@Component
public class DataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final String IMG = "https://images.unsplash.com/photo-%s?w=800&q=80&auto=format&fit=crop";
    private static final List<String> TABLES =
            List.of("order_items", "orders", "cart_items", "carts", "coupons", "products", "users");

    private final UserRepository users;
    private final ProductRepository products;
    private final CouponRepository coupons;
    private final OrderRepository orders;
    private final PasswordEncoder encoder;
    private final JdbcTemplate jdbc;
    private final DataSource dataSource;
    private final Clock clock;

    public DataSeeder(UserRepository users, ProductRepository products, CouponRepository coupons, OrderRepository orders,
                      PasswordEncoder encoder, JdbcTemplate jdbc, DataSource dataSource, Clock clock) {
        this.users = users; this.products = products; this.coupons = coupons; this.orders = orders;
        this.encoder = encoder; this.jdbc = jdbc; this.dataSource = dataSource; this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() == 0) {
            seed();
            log.info("Sample data loaded: {} users, {} products, {} coupons", users.count(), products.count(), coupons.count());
        }
    }

    /** Deletes everything, restarts ids at 1 and loads the sample data again. */
    @Transactional
    public void reset() {
        boolean mysql = isMySql();
        jdbc.execute(mysql ? "SET FOREIGN_KEY_CHECKS = 0" : "SET REFERENTIAL_INTEGRITY FALSE");
        for (String t : TABLES) jdbc.execute(mysql ? "TRUNCATE TABLE " + t : "TRUNCATE TABLE " + t + " RESTART IDENTITY");
        jdbc.execute(mysql ? "SET FOREIGN_KEY_CHECKS = 1" : "SET REFERENTIAL_INTEGRITY TRUE");
        seed();
    }

    private boolean isMySql() {
        try (Connection c = dataSource.getConnection()) {
            return c.getMetaData().getDatabaseProductName().toLowerCase().contains("mysql");
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read database type", e);
        }
    }

    private void seed() {
        User admin = user("Store Admin", "admin@shop.com", "Admin@123", Role.ADMIN);
        User john = user("John Carter", "john@shop.com", "John@1234", Role.CUSTOMER);
        user("Sara Hassan", "sara@shop.com", "Sara@1234", Role.CUSTOMER);

        List<Product> p = products.saveAll(List.of(
            product("Aurora Wireless Headphones", "Over-ear Bluetooth headphones with active noise cancelling, 40-hour battery and fast USB-C charging.", "6499.00", 25, "Electronics", "1505740420928-5e560c06d30e", 4.7),
            product("Retro Leather On-Ear Headphones", "Hand-finished leather cushions and brushed aluminium cups for a warm, vintage sound.", "4299.00", 12, "Electronics", "1484704849700-f032a568e944", 4.4),
            product("Studio Pro Over-Ear Headphones", "Reference-grade studio monitors with 50mm drivers and a detachable coiled cable.", "9999.00", 15, "Electronics", "1583394838336-acd977736f90", 4.8),
            product("Nova X Smartphone 128GB", "6.1-inch OLED display, triple camera system and all-day battery life.", "34999.00", 8, "Electronics", "1511707171634-5f897ff02aa9", 4.6),
            product("UltraBook Pro 14\" Laptop", "Aluminium unibody laptop with 16GB RAM, 512GB SSD and an 18-hour battery.", "62999.00", 5, "Electronics", "1517336714731-489689fd1ca8", 4.8),
            product("Pulse Smartwatch Series 5", "Heart-rate, sleep and workout tracking with a bright always-on display.", "12499.00", 20, "Electronics", "1546868871-7041f2a55e12", 4.5),
            product("BoomBox Portable Speaker", "Waterproof Bluetooth speaker with deep bass and 12 hours of playtime.", "3999.00", 30, "Electronics", "1608043152269-423dbba4e7e1", 4.6),
            product("Instant Retro Camera", "Point, shoot and print. Instant film camera with built-in flash.", "5899.00", 0, "Electronics", "1526170375885-4d8ecf77b99f", 4.3),
            product("Velocity Red Running Shoes", "Lightweight knit running shoes with responsive foam cushioning.", "5499.00", 18, "Footwear", "1542291026-7eec264c27ff", 4.6),
            product("Stealth Knit Sneakers", "All-black breathable knit sneakers for everyday comfort.", "4699.00", 22, "Footwear", "1491553895911-0055eca6402d", 4.4),
            product("Classic Air Sneakers", "Iconic white leather sneakers with visible air cushioning.", "5999.00", 3, "Footwear", "1600185365483-26d7a4cc7519", 4.7),
            product("Teal Suede Loafers", "Soft suede loafers with a flexible rubber sole.", "4199.00", 10, "Footwear", "1560343090-f0409e92791a", 4.2),
            product("Wayfarer Polarized Sunglasses", "Timeless frame with polarized UV400 lenses.", "2999.00", 40, "Accessories", "1572635196237-14b3f281503f", 4.5),
            product("Minimal White Watch", "Clean white dial, sapphire glass and a silicone strap.", "7499.00", 14, "Accessories", "1523275335684-37898b6baf30", 4.4),
            product("Urban Commuter Backpack", "Water-resistant 20L backpack with a padded 15-inch laptop sleeve.", "3499.00", 35, "Accessories", "1553062407-98eeb64c6a62", 4.7),
            product("Canvas Tote Bag", "Sturdy natural canvas tote for groceries, books and the beach.", "1199.00", 50, "Accessories", "1544816155-12df9643f363", 4.1),
            product("Copper Bomber Jacket", "Lightweight bomber jacket in a warm copper tone.", "6899.00", 9, "Fashion", "1591047139829-d91aecb6caea", 4.5),
            product("Essential Black Tee", "Heavyweight 100% organic cotton t-shirt with a relaxed fit.", "899.00", 100, "Fashion", "1618354691373-d851c5c3a990", 4.3),
            product("Noir Eau de Parfum 100ml", "Warm and woody fragrance with notes of amber, vanilla and cedar.", "4899.00", 16, "Beauty", "1585386959984-a4155224a1ad", 4.8),
            product("Daily Skincare Trio", "Cleanser, serum and moisturiser for a simple daily routine.", "2249.00", 27, "Beauty", "1571781926291-c477ebfd024b", 4.4),
            product("Botanical Wellness Set", "Natural oils, balm and soap made from plant-based ingredients.", "2749.00", 2, "Beauty", "1612817288484-6f916006741a", 4.6),
            product("Ceramic Morning Mug", "350ml matte ceramic mug, dishwasher and microwave safe.", "699.00", 60, "Home & Living", "1514228742587-6b1558fcca3d", 4.2),
            product("Insulated Steel Bottle 750ml", "Keeps drinks cold for 24 hours or hot for 12 hours.", "1499.00", 45, "Home & Living", "1602143407151-7111542de6e8", 4.6),
            product("Nordic Accent Chair", "Moulded seat on solid oak legs, a modern classic for any room.", "8999.00", 7, "Home & Living", "1592078615290-033ee584e267", 4.5)
        ));

        LocalDate today = LocalDate.now(clock);
        coupons.saveAll(List.of(
            new Coupon("WELCOME10", "10% off your order", DiscountType.PERCENTAGE, money("10"), money("0"), null,
                    today.minusDays(30), today.plusYears(1), null, 0),
            new Coupon("SAVE20", "20% off orders of EGP 2,000 or more (max EGP 1,000)", DiscountType.PERCENTAGE, money("20"),
                    money("2000"), money("1000"), today.minusDays(30), today.plusYears(1), null, 0),
            new Coupon("FLAT250", "EGP 250 off orders of EGP 1,500 or more", DiscountType.FIXED, money("250"), money("1500"), null,
                    today.minusDays(30), today.plusYears(1), null, 0),
            new Coupon("EXPIRED5", "Expired coupon (for negative tests)", DiscountType.PERCENTAGE, money("5"), money("0"),
                    null, today.minusDays(60), today.minusDays(1), null, 0),
            new Coupon("FUTURE25", "Not valid yet (for negative tests)", DiscountType.PERCENTAGE, money("25"), money("0"),
                    null, today.plusDays(30), today.plusDays(90), null, 0),
            new Coupon("LIMITED500", "Single-use coupon that is already used up", DiscountType.FIXED, money("500"),
                    money("0"), null, today.minusDays(10), today.plusDays(30), 1, 1)
        ));

        // Two historical orders for John so the "My Orders" page and admin dashboard have data.
        order(john, "ORD-SEED-00001", OrderStatus.DELIVERED, "12 Tahrir Street, Cairo, Egypt",
                List.of(p.get(0), p.get(17)), List.of(1, 2));
        order(john, "ORD-SEED-00002", OrderStatus.PENDING, "12 Tahrir Street, Cairo, Egypt",
                List.of(p.get(21)), List.of(2));
        log.debug("Admin user id {}", admin.getId());
    }

    private User user(String name, String email, String password, Role role) {
        User u = new User(name, email, encoder.encode(password), role);
        u.setCart(new Cart(u));
        return users.save(u);
    }

    private Product product(String name, String desc, String price, int stock, String cat, String photo, double rating) {
        return new Product(name, desc, money(price), stock, cat, String.format(IMG, photo), rating);
    }

    private void order(User user, String number, OrderStatus status, String address, List<Product> items, List<Integer> qty) {
        Order o = new Order();
        o.setUser(user);
        o.setOrderNumber(number);
        o.setStatus(status);
        o.setPaymentMethod(PaymentMethod.CARD);
        o.setShippingAddress(address);
        BigDecimal subtotal = BigDecimal.ZERO;
        for (int i = 0; i < items.size(); i++) {
            OrderItem oi = new OrderItem(o, items.get(i), qty.get(i));
            o.getItems().add(oi);
            subtotal = subtotal.add(oi.getLineTotal());
        }
        BigDecimal shipping = subtotal.compareTo(OrderService.FREE_SHIPPING_THRESHOLD) >= 0 ? money("0") : OrderService.SHIPPING_FEE;
        o.setSubtotal(money(subtotal.toPlainString()));
        o.setDiscount(money("0"));
        o.setShippingFee(shipping);
        o.setTotal(money(subtotal.add(shipping).toPlainString()));
        orders.save(o);
    }

    private static BigDecimal money(String v) { return new BigDecimal(v).setScale(2); }
}
