package com.ecommerce.project.service;

import com.ecommerce.project.config.AppClock;
import com.ecommerce.project.config.AppConstants;
import com.ecommerce.project.model.*;
import com.ecommerce.project.repositories.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class SeedService {

    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private SellerStoreRepository sellerStoreRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private AddressRepository addressRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private OfferRepository offerRepository;
    @Autowired private NotificationService notificationService;
    @Autowired private AuditService auditService;
    @Autowired private IdGeneratorService idGeneratorService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AppClock appClock;

    @PersistenceContext
    private EntityManager entityManager;

    private Role ensureRole(AppRole roleName) {
        return roleRepository.findByRoleName(roleName)
                .orElseGet(() -> roleRepository.save(new Role(roleName)));
    }

    @Transactional
    public void ensureDatabaseConstraintsAndSequences() {
        idGeneratorService.ensureAllSequences();
        entityManager.createNativeQuery(
                "DO $$ BEGIN " +
                "IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_products_non_negative_qty') THEN " +
                "ALTER TABLE products ADD CONSTRAINT chk_products_non_negative_qty CHECK (quantity >= 0); " +
                "END IF; " +
                "END $$;"
        ).executeUpdate();
    }

    @Transactional
    public void seedIfEmpty() {
        ensureDatabaseConstraintsAndSequences();
        if (userRepository.count() > 0 && productRepository.count() > 0) {
            return;
        }
        seedCoreMarketplace(true);
    }

    @Transactional
    public void resetToAssignmentBaseline(boolean includeExtendedCatalog) {
        ensureDatabaseConstraintsAndSequences();
        entityManager.createNativeQuery(
                "TRUNCATE TABLE audit_logs, notifications, gateway_events, idempotency_records, " +
                "c2c_offers, cart_items, carts, order_items, payments, orders, addresses, products, " +
                "seller_stores, categories, user_role, users RESTART IDENTITY CASCADE"
        ).executeUpdate();

        for (String seq : List.of(
                "seq_order_public", "seq_item_public", "seq_address_public",
                "seq_product_public", "seq_store_public", "seq_user_public", "seq_offer_public")) {
            entityManager.createNativeQuery("ALTER SEQUENCE " + seq + " RESTART WITH 2001").executeUpdate();
        }
        seedCoreMarketplace(includeExtendedCatalog);
    }

    private void seedCoreMarketplace(boolean includeExtendedCatalog) {
        Instant now = appClock.now();

        Role userRole = ensureRole(AppRole.ROLE_USER);
        Role sellerRole = ensureRole(AppRole.ROLE_SELLER);
        Role adminRole = ensureRole(AppRole.ROLE_ADMIN);

        User cust1 = createUser("CUST-1", "cust1", "Ayesha Khan", "ayesha.khan@bazaarlink.pk", "+923001234567", "Cust1@2026", userRole, now);
        User cust2 = createUser("CUST-2", "cust2", "Bilal Ahmed", "bilal.ahmed@bazaarlink.pk", "+923217654321", "Cust2@2026", userRole, now);
        User sellerAUser = createUser("SELLER-A", "sellera", "Hamza Tariq", "lahore.crafts@bazaarlink.pk", "+923014445566", "SellerA@2026", sellerRole, now);
        User sellerBUser = createUser("SELLER-B", "sellerb", "Zainab Raza", "karachi.tech@bazaarlink.pk", "+923338889900", "SellerB@2026", sellerRole, now);
        createUser("ADMIN-1", "admin1", "Platform Administrator", "admin@bazaarlink.pk", "+92519001122", "Admin@2026", adminRole, now);

        SellerStore storeA = createStore("STR-A", "Lahore Heritage & Lifestyle", "Lahore", "Punjab",
                "Handcrafted ceramics, traditional apparel, footwear, and home pieces from Lahore & Multan.", "+923014445566", sellerAUser, now);
        SellerStore storeB = createStore("STR-B", "Karachi Tech & Gear Hub", "Karachi", "Sindh",
                "Verified smartphones, laptops, accessories, electronics, and sports gear shipped nationwide.", "+923338889900", sellerBUser, now);

        Map<String, Category> cats = new LinkedHashMap<>();
        for (String catName : List.of(
                "Mobile Phones", "Laptops", "Electronics", "Home Appliances",
                "Furniture", "Clothing", "Shoes", "Accessories", "Books", "Sports Equipment")) {
            Category c = new Category();
            c.setCategoryName(catName);
            c.setSlug(catName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-"));
            c.setDescription("Pakistani C2C listings in " + catName);
            cats.put(catName, categoryRepository.save(c));
        }

        // Exact Assignment 01 baseline products
        Product prdA1 = createProduct("PRD-A1", "Handcrafted Blue Pottery Vase",
                "Authentic Multani glazed ceramic vase crafted by local artisans, ideal for living room decor.",
                10, "2500.00", "0.00", ProductCondition.NEW, true, true, "prd-pottery.svg",
                cats.get("Home Appliances"), storeA, now);

        Product prdA2 = createProduct("PRD-A2", "Peshawari Leather Chappal Classic",
                "Hand-stitched pure cowhide leather Peshawari chappal with durable tyre sole.",
                2, "1500.00", "20.00", ProductCondition.NEW, true, true, "prd-shoes.svg",
                cats.get("Shoes"), storeA, now);

        Product prdB1 = createProduct("PRD-B1", "Baseus 20W Fast USB-C Charger",
                "Compact 20W PD fast charger with Pakistan 3-pin adapter support, sealed box.",
                5, "1000.00", "20.00", ProductCondition.NEW, true, true, "prd-accessory.svg",
                cats.get("Accessories"), storeB, now);

        if (includeExtendedCatalog) {
            seedExtendedCatalog(cats, storeA, storeB, now);
        }

        // Addresses (ADR-301 for CUST-1, ADR-302 for CUST-2)
        Address adr301 = createAddress("ADR-301", cust1, "Ayesha Khan", "+923001234567",
                "House 12, Street 4", "F-10 Markaz", "Rawalpindi", "Punjab", "Pakistan", "46000");
        Address adr302 = createAddress("ADR-302", cust2, "Bilal Ahmed", "+923217654321",
                "Flat 5B, Block C, Gulberg III", "Main Boulevard", "Lahore", "Punjab", "Pakistan", "54660");

        // Exact Assignment 01 Orders ORD-1001 to ORD-1005
        createSeededOrder("ORD-1001", cust1, adr301, OrderStatus.PLACED, PaymentMethod.CARD, PaymentStatus.SUCCEEDED,
                now.minus(20, ChronoUnit.HOURS), null,
                List.of(
                        new SeedOrderLine("ITM-1001", prdA1, 1, FulfilmentStatus.PENDING),
                        new SeedOrderLine("ITM-1002", prdB1, 2, FulfilmentStatus.PENDING)
                ));

        createSeededOrder("ORD-1002", cust2, adr302, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING,
                now.minus(15, ChronoUnit.HOURS), null,
                List.of(
                        new SeedOrderLine("ITM-1003", prdB1, 1, FulfilmentStatus.PENDING)
                ));

        createSeededOrder("ORD-1003", cust1, adr301, OrderStatus.PENDING_PAYMENT, PaymentMethod.CARD, PaymentStatus.PENDING,
                now.minus(5, ChronoUnit.MINUTES), now.plus(25, ChronoUnit.MINUTES),
                List.of(
                        new SeedOrderLine("ITM-1004", prdA1, 1, FulfilmentStatus.PENDING)
                ));

        createSeededOrder("ORD-1004", cust1, adr301, OrderStatus.PLACED, PaymentMethod.CARD, PaymentStatus.SUCCEEDED,
                now.minus(48, ChronoUnit.HOURS), null,
                List.of(
                        new SeedOrderLine("ITM-1005", prdA2, 1, FulfilmentStatus.SHIPPED)
                ));

        createSeededOrder("ORD-1005", cust1, adr301, OrderStatus.COMPLETED, PaymentMethod.CARD, PaymentStatus.SUCCEEDED,
                now.minus(120, ChronoUnit.HOURS), null,
                List.of(
                        new SeedOrderLine("ITM-1006", prdA1, 1, FulfilmentStatus.DELIVERED)
                ));

        if (includeExtendedCatalog) {
            Offer demoOffer = new Offer();
            demoOffer.setPublicId("OFR-1001");
            demoOffer.setProduct(prdB1);
            demoOffer.setStore(storeB);
            demoOffer.setBuyer(cust1);
            demoOffer.setQuantity(1);
            demoOffer.setListedUnitPrice(prdB1.getSpecialPrice());
            demoOffer.setOfferedUnitPrice(new BigDecimal("720.00"));
            demoOffer.setBuyerMessage("Would you accept PKR 720 if I order today?");
            demoOffer.setStatus(OfferStatus.PENDING);
            demoOffer.setExpiresAt(now.plus(48, ChronoUnit.HOURS));
            demoOffer.setCreatedAt(now.minus(2, ChronoUnit.HOURS));
            demoOffer.setUpdatedAt(now.minus(2, ChronoUnit.HOURS));
            offerRepository.save(demoOffer);

            notificationService.notifyUser(cust1.getUserId(), "Welcome to BazaarLink",
                    "Explore verified Pakistani C2C listings in PKR with Cash on Delivery or Card Sandbox.", "SYSTEM", "WELCOME");
            notificationService.notifyUser(sellerBUser.getUserId(), "New Offer Received (OFR-1001)",
                    "cust1 offered PKR 720.00 for Baseus 20W Fast USB-C Charger.", "OFFER", "OFR-1001");
            auditService.record("SEED_INITIALIZED", "SYSTEM", "BAZAARLINK", "SUCCESS",
                    "Seeded 5 demo accounts, 2 stores, 10 categories, 24 products, and 5 baseline orders");
        }
    }

    private void seedExtendedCatalog(Map<String, Category> cats, SellerStore storeA, SellerStore storeB, Instant now) {
        // Mobile Phones
        createProduct("PRD-1004", "Samsung Galaxy A55 5G (8GB/256GB PTA)",
                "Official PTA approved dual-SIM Samsung Galaxy A55 5G in Awesome Navy, complete box & warranty.",
                6, "128000.00", "5.00", ProductCondition.NEW, true, true, "prd-phone.svg",
                cats.get("Mobile Phones"), storeB, now);
        createProduct("PRD-1005", "iPhone 13 128GB Non-PTA Clean",
                "Mint condition pre-owned iPhone 13 Midnight, 89% battery health, zero repairs.",
                3, "115000.00", "8.00", ProductCondition.LIKE_NEW, true, false, "prd-phone.svg",
                cats.get("Mobile Phones"), storeB, now);
        createProduct("PRD-1006", "Redmi Note 13 Pro 256GB",
                "AMOLED 120Hz display, 200MP camera, 67W turbo charger included, PTA approved.",
                9, "74000.00", "10.00", ProductCondition.NEW, true, false, "prd-phone.svg",
                cats.get("Mobile Phones"), storeB, now);

        // Laptops
        createProduct("PRD-1007", "Lenovo ThinkPad T14 Gen 2 Core i5",
                "11th Gen Core i5, 16GB RAM, 512GB NVMe SSD, backlit keyboard, Grade-A refurbished import.",
                4, "98000.00", "10.00", ProductCondition.REFURBISHED, true, true, "prd-laptop.svg",
                cats.get("Laptops"), storeB, now);
        createProduct("PRD-1008", "HP Pavilion 15 Ryzen 5 5500U",
                "15.6-inch FHD IPS laptop, 8GB RAM, 512GB SSD, gently used for university coursework.",
                2, "92000.00", "5.00", ProductCondition.USED, true, false, "prd-laptop.svg",
                cats.get("Laptops"), storeB, now);

        // Electronics
        createProduct("PRD-1009", "Audionic Max 550 Bluetooth Speaker",
                "Wireless portable speaker with deep bass and FM support for outdoor gatherings.",
                12, "8500.00", "15.00", ProductCondition.NEW, true, false, "prd-electronics.svg",
                cats.get("Electronics"), storeB, now);
        createProduct("PRD-1010", "Anker Soundcore Life Q20 ANC Headphones",
                "Hybrid active noise cancelling wireless headphones with 40-hour battery backup.",
                7, "16500.00", "10.00", ProductCondition.NEW, true, true, "prd-electronics.svg",
                cats.get("Electronics"), storeB, now);

        // Home Appliances
        createProduct("PRD-1011", "Kenwood Electric Kettle 1.7L Stainless",
                "Fast-boil stainless steel electric kettle with auto shut-off safety.",
                8, "6800.00", "12.00", ProductCondition.NEW, true, false, "prd-appliance.svg",
                cats.get("Home Appliances"), storeA, now);
        createProduct("PRD-1012", "Westpoint 3-in-1 Juicer Blender Grinder",
                "Heavy-duty 600W kitchen blender and dry spice mill with unbreakable jar.",
                5, "13500.00", "10.00", ProductCondition.NEW, true, false, "prd-appliance.svg",
                cats.get("Home Appliances"), storeA, now);

        // Furniture
        createProduct("PRD-1013", "Sheesham Wood Study Desk 4ft",
                "Solid Chiniot Sheesham wood workstation desk with two storage drawers.",
                3, "32000.00", "10.00", ProductCondition.NEW, true, true, "prd-furniture.svg",
                cats.get("Furniture"), storeA, now);
        createProduct("PRD-1014", "Ergonomic Mesh Office Chair",
                "Adjustable lumbar support swivel chair, lightly used for 4 months in home office.",
                4, "19500.00", "15.00", ProductCondition.LIKE_NEW, true, false, "prd-furniture.svg",
                cats.get("Furniture"), storeA, now);

        // Clothing
        createProduct("PRD-1015", "Embroidered Unstitched 3-Piece Lawn Suit",
                "Premium summer cotton lawn printed shirt, embroidered neckline, chiffon dupatta.",
                14, "5400.00", "15.00", ProductCondition.NEW, true, true, "prd-clothing.svg",
                cats.get("Clothing"), storeA, now);
        createProduct("PRD-1016", "Men's Egyptian Cotton Shalwar Kameez",
                "Tailored charcoal wash-and-wear festive shalwar kameez, size Medium/Large.",
                11, "4800.00", "10.00", ProductCondition.NEW, true, false, "prd-clothing.svg",
                cats.get("Clothing"), storeA, now);

        // Shoes
        createProduct("PRD-1017", "Servis Cheetah Mesh Running Shoes",
                "Breathable cushioned running trainers for daily jogging and gym sessions.",
                9, "4500.00", "10.00", ProductCondition.NEW, true, false, "prd-shoes.svg",
                cats.get("Shoes"), storeA, now);
        createProduct("PRD-1018", "Bata Formal Oxford Derby Shoes",
                "Polished black leather formal shoes, worn once for convocation.",
                2, "6200.00", "25.00", ProductCondition.LIKE_NEW, true, false, "prd-shoes.svg",
                cats.get("Shoes"), storeA, now);

        // Accessories
        createProduct("PRD-1019", "Handstitched Genuine Leather Wallet",
                "Slim bi-fold RFID-protected cowhide wallet crafted in Sialkot.",
                18, "2200.00", "10.00", ProductCondition.NEW, true, false, "prd-accessory.svg",
                cats.get("Accessories"), storeA, now);
        createProduct("PRD-1020", "Casio MTP Classic Analog Wristwatch",
                "Water-resistant stainless steel analog watch with date display, box included.",
                5, "11500.00", "8.00", ProductCondition.NEW, true, false, "prd-accessory.svg",
                cats.get("Accessories"), storeB, now);

        // Books
        createProduct("PRD-1021", "Clean Code by Robert C. Martin (Paperback)",
                "A Handbook of Agile Software Craftsmanship, clean crisp pages without highlights.",
                10, "1800.00", "10.00", ProductCondition.NEW, true, false, "prd-book.svg",
                cats.get("Books"), storeA, now);
        createProduct("PRD-1022", "Designing Data-Intensive Applications",
                "Essential systems engineering book by Martin Kleppmann, gently read.",
                4, "2400.00", "15.00", ProductCondition.LIKE_NEW, true, true, "prd-book.svg",
                cats.get("Books"), storeB, now);

        // Sports Equipment
        createProduct("PRD-1023", "CA Gold Tape-Ball & Hard-Ball Cricket Bat",
                "Seasoned Grade-1 Kashmir willow cricket bat from Sialkot with toe guard.",
                6, "9500.00", "10.00", ProductCondition.NEW, true, true, "prd-sports.svg",
                cats.get("Sports Equipment"), storeB, now);
        createProduct("PRD-1024", "Sialkot Hand-Stitched Match Football Size 5",
                "FIFA-grade polyurethane match football with air pump pin included.",
                15, "3200.00", "12.00", ProductCondition.NEW, true, false, "prd-sports.svg",
                cats.get("Sports Equipment"), storeB, now);
    }

    private User createUser(String publicId, String username, String fullName, String email,
                            String phone, String rawPassword, Role role, Instant now) {
        User u = new User(username, email, passwordEncoder.encode(rawPassword));
        u.setPublicId(publicId);
        u.setFullName(fullName);
        u.setPhone(phone);
        u.setActive(true);
        u.setCreatedAt(now);
        u.setRoles(new HashSet<>(Set.of(role)));
        return userRepository.save(u);
    }

    private SellerStore createStore(String publicId, String name, String city, String province,
                                    String desc, String phone, User owner, Instant now) {
        SellerStore store = new SellerStore();
        store.setPublicId(publicId);
        store.setStoreName(name);
        store.setCity(city);
        store.setProvince(province);
        store.setDescription(desc);
        store.setContactPhone(phone);
        store.setActive(true);
        store.setCreatedAt(now);
        store.setOwner(owner);
        SellerStore saved = sellerStoreRepository.save(store);
        owner.setSellerStore(saved);
        return saved;
    }

    private Product createProduct(String publicId, String name, String desc, int qty,
                                  String priceStr, String discountStr, ProductCondition condition,
                                  boolean active, boolean featured, String image,
                                  Category category, SellerStore store, Instant now) {
        BigDecimal price = new BigDecimal(priceStr).setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = new BigDecimal(discountStr).setScale(2, RoundingMode.HALF_UP);
        BigDecimal factor = BigDecimal.ONE.subtract(discount.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP));
        BigDecimal special = price.multiply(factor).setScale(2, RoundingMode.HALF_UP);

        Product p = new Product();
        p.setPublicId(publicId);
        p.setProductName(name);
        p.setDescription(desc);
        p.setQuantity(qty);
        p.setPrice(price);
        p.setDiscount(discount);
        p.setSpecialPrice(special);
        p.setCondition(condition);
        p.setActive(active);
        p.setFeatured(featured);
        p.setImage(image);
        p.setCategory(category);
        p.setSellerStore(store);
        p.setUser(store.getOwner());
        p.setCreatedAt(now);
        p.setUpdatedAt(now);
        return productRepository.save(p);
    }

    private Address createAddress(String publicId, User user, String recipient, String phone,
                                  String street, String building, String city, String state,
                                  String country, String postalCode) {
        Address a = new Address();
        a.setPublicId(publicId);
        a.setUser(user);
        a.setRecipientName(recipient);
        a.setPhone(phone);
        a.setStreet(street);
        a.setBuildingName(building);
        a.setCity(city);
        a.setState(state);
        a.setCountry(country);
        a.setPostalCode(postalCode);
        return addressRepository.save(a);
    }

    private record SeedOrderLine(String itemPublicId, Product product, int qty, FulfilmentStatus status) {}

    private void createSeededOrder(String orderPublicId, User customer, Address address,
                                   OrderStatus orderStatus, PaymentMethod method, PaymentStatus payStatus,
                                   Instant createdAt, Instant expiresAt, List<SeedOrderLine> lines) {
        Order order = new Order();
        order.setPublicId(orderPublicId);
        order.setCustomer(customer);
        order.setCustomerPublicId(customer.getPublicId());
        order.setEmail(customer.getEmail());
        order.setStatus(orderStatus);
        order.setCurrency(AppConstants.CURRENCY_PKR);
        order.setShippingRecipientName(address.getRecipientName());
        order.setShippingPhone(address.getPhone());
        order.setShippingStreet(address.getStreet());
        order.setShippingBuildingName(address.getBuildingName());
        order.setShippingCity(address.getCity());
        order.setShippingState(address.getState());
        order.setShippingCountry(address.getCountry());
        order.setShippingPostalCode(address.getPostalCode());
        order.setSourceAddressPublicId(address.getPublicId());
        order.setCreatedAt(createdAt);
        order.setUpdatedAt(createdAt);
        order.setExpiresAt(expiresAt);

        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (SeedOrderLine line : lines) {
            BigDecimal unit = line.product().getSpecialPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = unit.multiply(BigDecimal.valueOf(line.qty())).setScale(2, RoundingMode.HALF_UP);
            total = total.add(lineTotal);

            OrderItem oi = new OrderItem();
            oi.setPublicId(line.itemPublicId());
            oi.setOrder(order);
            oi.setProduct(line.product());
            oi.setProductPublicId(line.product().getPublicId());
            oi.setProductName(line.product().getProductName());
            oi.setStore(line.product().getSellerStore());
            oi.setStorePublicId(line.product().getSellerStore().getPublicId());
            oi.setQuantity(line.qty());
            oi.setUnitPrice(unit);
            oi.setLineTotal(lineTotal);
            oi.setFulfilmentStatus(line.status());
            oi.setUpdatedAt(createdAt);
            order.getOrderItems().add(oi);
        }
        order.setTotalAmount(total);

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setMethod(method);
        payment.setStatus(payStatus);
        payment.setAmount(total);
        payment.setCurrency(AppConstants.CURRENCY_PKR);
        payment.setProvider(method == PaymentMethod.COD ? "COD" : "BAZAARLINK_SANDBOX");
        payment.setExpiresAt(expiresAt);
        payment.setUpdatedAt(createdAt);
        order.setPayment(payment);

        orderRepository.save(order);
    }
}
