package com.ecommerce.project.service;

import com.ecommerce.project.config.AppClock;
import com.ecommerce.project.config.AppConstants;
import com.ecommerce.project.exceptions.V1ApiException;
import com.ecommerce.project.model.*;
import com.ecommerce.project.payload.v1.V1Dtos.*;
import com.ecommerce.project.repositories.*;
import com.ecommerce.project.util.AuthUtil;
import com.ecommerce.project.util.StrictJsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class OrderV1Service {

    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("^ORD-[0-9]+$");
    private static final Pattern ITEM_ID_PATTERN = Pattern.compile("^ITM-[0-9]+$");
    private static final Pattern ADDRESS_ID_PATTERN = Pattern.compile("^ADR-[0-9]+$");

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private IdempotencyRecordRepository idempotencyRecordRepository;

    @Autowired
    private GatewayEventRepository gatewayEventRepository;

    @Autowired
    private OfferRepository offerRepository;

    @Autowired
    private IdGeneratorService idGeneratorService;

    @Autowired
    private SandboxPaymentGatewayService gatewayService;

    @Autowired
    private GatewaySignatureUtil gatewaySignatureUtil;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private AuthUtil authUtil;

    @Autowired
    private AppClock appClock;

    @Autowired
    private StrictJsonParser jsonParser;

    @Autowired
    private OrderExpiryService orderExpiryService;

    @Value("${app.gateway.payment-window-minutes:30}")
    private int paymentWindowMinutes;

    public record PlaceOrderResult(boolean created, OrderDto order) {}

    private String sha256(String input) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private void validateOrderIdFormat(String orderId) {
        if (orderId == null || !ORDER_ID_PATTERN.matcher(orderId).matches()) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_ORDER_ID",
                    "orderId must match format ORD-<digits>.");
        }
    }

    private void validateItemIdFormat(String itemId) {
        if (itemId == null || !ITEM_ID_PATTERN.matcher(itemId).matches()) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY",
                    "itemId must match format ITM-<digits>.");
        }
    }

    private void ensureCustomerOnlyRole() {
        if (!authUtil.isCustomerOnly()) {
            throw new V1ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Only customer accounts may perform this operation.");
        }
    }

    private void expireOverduePendingOrders() {
        orderExpiryService.expireOverduePendingOrders();
    }

    private ShippingAddressDto mapAddress(Order order) {
        String building = order.getShippingBuildingName();
        return new ShippingAddressDto(
                order.getShippingRecipientName(),
                order.getShippingPhone(),
                order.getShippingStreet(),
                (building != null && !building.isBlank()) ? building : null,
                order.getShippingCity(),
                order.getShippingState(),
                order.getShippingCountry(),
                order.getShippingPostalCode()
        );
    }

    private OrderItemDto mapOrderItem(OrderItem item) {
        return new OrderItemDto(
                item.getPublicId(),
                item.getProductPublicId(),
                item.getProductName(),
                item.getStorePublicId(),
                item.getQuantity(),
                StrictJsonParser.moneyString(item.getUnitPrice()),
                StrictJsonParser.moneyString(item.getLineTotal()),
                item.getFulfilmentStatus().name()
        );
    }

    private OrderDto mapFullOrder(Order order, boolean includeCustomer) {
        List<OrderItemDto> itemDtos = order.getOrderItems().stream()
                .map(this::mapOrderItem)
                .toList();

        Payment payment = order.getPayment();
        PaymentSummaryDto paymentSummary = new PaymentSummaryDto(
                payment.getMethod().name(),
                payment.getStatus().name(),
                StrictJsonParser.moneyString(payment.getAmount()),
                payment.getCurrency()
        );

        CustomerSummaryDto customerSummary = includeCustomer
                ? new CustomerSummaryDto(order.getCustomerPublicId(), order.getEmail())
                : null;

        return new OrderDto(
                order.getPublicId(),
                order.getStatus().name(),
                StrictJsonParser.moneyString(order.getTotalAmount()),
                order.getCurrency(),
                itemDtos,
                mapAddress(order),
                paymentSummary,
                customerSummary,
                StrictJsonParser.utcIso(order.getCreatedAt()),
                StrictJsonParser.utcIso(order.getUpdatedAt())
        );
    }

    private SellerOrderDto mapSellerOrder(Order order, Long storeDbId) {
        List<OrderItem> ownItems = order.getOrderItems().stream()
                .filter(oi -> oi.getStore() != null && oi.getStore().getStoreId().equals(storeDbId))
                .toList();

        List<OrderItemDto> itemDtos = ownItems.stream().map(this::mapOrderItem).toList();
        BigDecimal subtotal = ownItems.stream()
                .map(OrderItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return new SellerOrderDto(
                order.getPublicId(),
                order.getStatus().name(),
                itemDtos,
                StrictJsonParser.moneyString(subtotal),
                order.getCurrency(),
                mapAddress(order),
                StrictJsonParser.utcIso(order.getCreatedAt())
        );
    }

    // E-01: POST /api/v1/orders
    @Transactional
    public PlaceOrderResult placeOrder(String idempotencyKey, String rawBody) {
        ensureCustomerOnlyRole();

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "MISSING_IDEMPOTENCY_KEY",
                    "Idempotency-Key header is required.");
        }
        String cleanKey = idempotencyKey.trim();
        if (cleanKey.length() > 64) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY",
                    "Idempotency-Key must be between 1 and 64 characters.");
        }

        JsonNode body = jsonParser.parseObject(rawBody, Set.of("addressId", "paymentMethod"));
        if (!body.hasNonNull("addressId") || !body.get("addressId").isTextual()) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_ADDRESS",
                    "The specified delivery address is invalid or unavailable.");
        }
        String addressPublicId = body.get("addressId").asText().trim();
        if (!ADDRESS_ID_PATTERN.matcher(addressPublicId).matches()) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_ADDRESS",
                    "The specified delivery address is invalid or unavailable.");
        }

        if (!body.hasNonNull("paymentMethod") || !body.get("paymentMethod").isTextual()) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT_METHOD",
                    "paymentMethod must be COD or CARD.");
        }
        String methodText = body.get("paymentMethod").asText();
        PaymentMethod paymentMethod;
        if ("COD".equals(methodText)) {
            paymentMethod = PaymentMethod.COD;
        } else if ("CARD".equals(methodText)) {
            paymentMethod = PaymentMethod.CARD;
        } else {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT_METHOD",
                    "paymentMethod must be COD or CARD.");
        }

        User customer = authUtil.loggedInUser();
        String requestHash = sha256(addressPublicId + "|" + paymentMethod.name());

        Optional<IdempotencyRecord> existingRecord = idempotencyRecordRepository
                .findByCustomerIdAndIdempotencyKey(customer.getUserId(), cleanKey);
        if (existingRecord.isPresent()) {
            IdempotencyRecord rec = existingRecord.get();
            if (!rec.getRequestHash().equals(requestHash)) {
                throw new V1ApiException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_CONFLICT",
                        "Idempotency-Key was already used with a different request payload.");
            }
            orderExpiryService.expireOverduePendingOrders();
            Order existingOrder = orderRepository.findWithDetailsByPublicId(rec.getOrderPublicId())
                    .orElseThrow(() -> new V1ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Recorded order missing."));
            return new PlaceOrderResult(false, mapFullOrder(existingOrder, false));
        }

        Cart cart = cartRepository.findCartByUserId(customer.getUserId());
        if (cart == null || cart.getCartItems() == null || cart.getCartItems().isEmpty()) {
            throw new V1ApiException(HttpStatus.CONFLICT, "EMPTY_CART",
                    "Cannot place an order with an empty cart.");
        }

        Address address = addressRepository.findByPublicIdAndUserUserId(addressPublicId, customer.getUserId())
                .orElseThrow(() -> new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_ADDRESS",
                        "The specified delivery address is invalid or unavailable."));

        Instant now = appClock.now();
        Order order = new Order();
        order.setPublicId(idGeneratorService.nextOrderId());
        order.setCustomer(customer);
        order.setCustomerPublicId(customer.getPublicId());
        order.setEmail(customer.getEmail());
        order.setStatus(paymentMethod == PaymentMethod.COD ? OrderStatus.PLACED : OrderStatus.PENDING_PAYMENT);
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
        order.setExpiresAt(paymentMethod == PaymentMethod.CARD
                ? now.plus(paymentWindowMinutes, ChronoUnit.MINUTES)
                : null);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);

        BigDecimal totalAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        List<CartItem> cartItemsSnapshot = new ArrayList<>(cart.getCartItems());
        Set<Long> sellerUserIdsToNotify = new HashSet<>();

        for (CartItem cartItem : cartItemsSnapshot) {
            Product product = productRepository.findById(cartItem.getProduct().getProductId())
                    .orElseThrow(() -> new V1ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                            "One or more items are not available in the requested quantity."));

            int updated = productRepository.reserveStock(product.getProductId(), cartItem.getQuantity());
            if (updated == 0) {
                throw new V1ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                        "One or more items are not available in the requested quantity.");
            }

            BigDecimal unitPrice = product.getSpecialPrice().setScale(2, RoundingMode.HALF_UP);
            if (cartItem.getAcceptedOfferId() != null) {
                Offer offer = offerRepository.findById(cartItem.getAcceptedOfferId()).orElse(null);
                if (offer != null
                        && offer.getBuyer().getUserId().equals(customer.getUserId())
                        && offer.getProduct().getProductId().equals(product.getProductId())
                        && (offer.getStatus() == OfferStatus.ACCEPTED || offer.getStatus() == OfferStatus.CONVERTED_TO_CART)) {
                    unitPrice = (offer.getCounterUnitPrice() != null
                            ? offer.getCounterUnitPrice()
                            : offer.getOfferedUnitPrice()).setScale(2, RoundingMode.HALF_UP);
                    offer.setStatus(OfferStatus.CONVERTED_TO_CART);
                    offer.setUpdatedAt(now);
                    offerRepository.save(offer);
                }
            }

            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            totalAmount = totalAmount.add(lineTotal);

            OrderItem orderItem = new OrderItem();
            orderItem.setPublicId(idGeneratorService.nextOrderItemId());
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setProductPublicId(product.getPublicId());
            orderItem.setProductName(product.getProductName());
            orderItem.setStore(product.getSellerStore());
            orderItem.setStorePublicId(product.getSellerStore().getPublicId());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(unitPrice);
            orderItem.setLineTotal(lineTotal);
            orderItem.setFulfilmentStatus(FulfilmentStatus.PENDING);
            orderItem.setUpdatedAt(now);
            order.getOrderItems().add(orderItem);

            if (product.getUser() != null) {
                sellerUserIdsToNotify.add(product.getUser().getUserId());
            }
        }

        order.setTotalAmount(totalAmount);

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setMethod(paymentMethod);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setAmount(totalAmount);
        payment.setCurrency(AppConstants.CURRENCY_PKR);
        payment.setProvider(paymentMethod == PaymentMethod.COD ? "COD" : "BAZAARLINK_SANDBOX");
        payment.setExpiresAt(order.getExpiresAt());
        payment.setUpdatedAt(now);
        order.setPayment(payment);

        Order savedOrder = orderRepository.save(order);

        IdempotencyRecord record = new IdempotencyRecord();
        record.setCustomerId(customer.getUserId());
        record.setIdempotencyKey(cleanKey);
        record.setRequestHash(requestHash);
        record.setOrderPublicId(savedOrder.getPublicId());
        record.setCreatedAt(now);
        idempotencyRecordRepository.save(record);

        cart.getCartItems().clear();
        cart.setTotalPrice(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        cartRepository.save(cart);

        notificationService.notifyUser(
                customer.getUserId(),
                "Order Created (" + savedOrder.getPublicId() + ")",
                paymentMethod == PaymentMethod.COD
                        ? "Your Cash on Delivery order totaling PKR " + StrictJsonParser.moneyString(totalAmount) + " has been placed."
                        : "Your Card order totaling PKR " + StrictJsonParser.moneyString(totalAmount) + " is awaiting payment within 30 minutes.",
                "ORDER",
                savedOrder.getPublicId()
        );

        if (savedOrder.getStatus() == OrderStatus.PLACED) {
            for (Long sellerUid : sellerUserIdsToNotify) {
                notificationService.notifyUser(
                        sellerUid,
                        "New Order Received",
                        "You have new items to fulfil in order " + savedOrder.getPublicId() + ".",
                        "ORDER",
                        savedOrder.getPublicId()
                );
            }
        }

        auditService.record("ORDER_PLACED", "ORDER", savedOrder.getPublicId(), "SUCCESS",
                "method=" + paymentMethod + " total=" + StrictJsonParser.moneyString(totalAmount) + " PKR");

        return new PlaceOrderResult(true, mapFullOrder(savedOrder, false));
    }

    // E-02: GET /api/v1/orders
    @Transactional
    public OrderListResponse listOrders(String statusParam, String pageParam, String pageSizeParam,
                                        String sortByParam, String sortOrderParam) {
        OrderStatus statusFilter = null;
        if (statusParam != null && !statusParam.isBlank()) {
            try {
                statusFilter = OrderStatus.valueOf(statusParam);
            } catch (IllegalArgumentException e) {
                throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_STATUS_FILTER",
                        "status must be PENDING_PAYMENT, PLACED, COMPLETED, or CANCELLED.");
            }
        }

        int page = AppConstants.V1_DEFAULT_PAGE;
        if (pageParam != null && !pageParam.isBlank()) {
            try {
                page = Integer.parseInt(pageParam);
                if (page < 1) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE",
                        "page must be an integer greater than or equal to 1.");
            }
        }

        int pageSize = AppConstants.V1_DEFAULT_PAGE_SIZE;
        if (pageSizeParam != null && !pageSizeParam.isBlank()) {
            try {
                pageSize = Integer.parseInt(pageSizeParam);
                if (pageSize < 1 || pageSize > AppConstants.V1_MAX_PAGE_SIZE) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE_SIZE",
                        "pageSize must be an integer between 1 and 100.");
            }
        }

        String sortBy = (sortByParam == null || sortByParam.isBlank()) ? "createdAt" : sortByParam;
        if (!"createdAt".equals(sortBy) && !"totalAmount".equals(sortBy)) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_SORT_FIELD",
                    "sortBy must be createdAt or totalAmount.");
        }

        String sortOrder = (sortOrderParam == null || sortOrderParam.isBlank()) ? "desc" : sortOrderParam;
        if (!"asc".equals(sortOrder) && !"desc".equals(sortOrder)) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_SORT_ORDER",
                    "sortOrder must be asc or desc.");
        }

        expireOverduePendingOrders();

        Sort sort = "asc".equals(sortOrder) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        if (!"orderId".equals(sortBy)) {
            sort = sort.and(Sort.by("orderId").descending());
        }
        Pageable pageable = PageRequest.of(page - 1, pageSize, sort);

        boolean isAdmin = authUtil.isAdmin();
        boolean isSeller = !isAdmin && authUtil.isSeller();
        Long callerId = authUtil.loggedInUserId();
        Long callerStoreId = authUtil.loggedInStoreDbId();

        final OrderStatus finalStatusFilter = statusFilter;
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (isAdmin) {
                // Admin sees all orders
            } else if (isSeller) {
                if (callerStoreId == null) {
                    predicates.add(cb.disjunction());
                } else {
                    Subquery<Long> sq = query.subquery(Long.class);
                    Root<OrderItem> oiRoot = sq.from(OrderItem.class);
                    sq.select(cb.literal(1L))
                            .where(
                                    cb.equal(oiRoot.get("order"), root),
                                    cb.equal(oiRoot.get("store").get("storeId"), callerStoreId)
                            );
                    predicates.add(cb.exists(sq));
                    predicates.add(cb.notEqual(root.get("status"), OrderStatus.PENDING_PAYMENT));
                }
            } else {
                predicates.add(cb.equal(root.get("customer").get("userId"), callerId));
            }

            if (finalStatusFilter != null) {
                predicates.add(cb.equal(root.get("status"), finalStatusFilter));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Order> orderPage = orderRepository.findAll(spec, pageable);
        List<Object> data = new ArrayList<>();
        for (Order order : orderPage.getContent()) {
            if (isSeller) {
                data.add(mapSellerOrder(order, callerStoreId));
            } else {
                data.add(mapFullOrder(order, isAdmin));
            }
        }

        long totalItems = orderPage.getTotalElements();
        int totalPages = totalItems == 0 ? 0 : orderPage.getTotalPages();
        return new OrderListResponse(data, new PageMetaDto(page, pageSize, totalItems, totalPages));
    }

    // E-03: GET /api/v1/orders/{orderId}
    @Transactional
    public Object getOrder(String orderPublicId) {
        validateOrderIdFormat(orderPublicId);
        expireOverduePendingOrders();

        Order order = orderRepository.findWithDetailsByPublicId(orderPublicId)
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found."));

        boolean isAdmin = authUtil.isAdmin();
        if (isAdmin) {
            return mapFullOrder(order, true);
        }

        boolean isSeller = authUtil.isSeller();
        if (isSeller) {
            Long storeId = authUtil.loggedInStoreDbId();
            if (order.getStatus() == OrderStatus.PENDING_PAYMENT || storeId == null) {
                throw new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found.");
            }
            boolean hasOwnItem = order.getOrderItems().stream()
                    .anyMatch(oi -> oi.getStore() != null && oi.getStore().getStoreId().equals(storeId));
            if (!hasOwnItem) {
                throw new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found.");
            }
            return mapSellerOrder(order, storeId);
        }

        Long customerId = authUtil.loggedInUserId();
        if (!order.getCustomer().getUserId().equals(customerId)) {
            throw new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found.");
        }
        return mapFullOrder(order, false);
    }

    // E-04: POST /api/v1/orders/{orderId}/cancellation
    @Transactional
    public OrderDto cancelOrder(String orderPublicId, String rawBody) {
        boolean isAdmin = authUtil.isAdmin();
        if (!isAdmin && !authUtil.isCustomerOnly()) {
            throw new V1ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Sellers are not permitted to cancel orders.");
        }

        validateOrderIdFormat(orderPublicId);

        String reason = null;
        if (rawBody != null && !rawBody.isBlank()) {
            JsonNode body = jsonParser.parseObject(rawBody, Set.of("reason"));
            if (body.has("reason") && !body.get("reason").isNull()) {
                if (!body.get("reason").isTextual()) {
                    throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "reason must be a string.");
                }
                reason = body.get("reason").asText();
                if (reason.length() > 200) {
                    throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY",
                            "reason must not exceed 200 characters.");
                }
            }
        }

        expireOverduePendingOrders();

        Order order = orderRepository.findWithDetailsByPublicId(orderPublicId)
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found."));

        if (!isAdmin && !order.getCustomer().getUserId().equals(authUtil.loggedInUserId())) {
            throw new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found.");
        }

        boolean hasShippedOrDelivered = order.getOrderItems().stream()
                .anyMatch(oi -> oi.getFulfilmentStatus() == FulfilmentStatus.SHIPPED
                        || oi.getFulfilmentStatus() == FulfilmentStatus.DELIVERED);
        boolean eligibleStatus = order.getStatus() == OrderStatus.PENDING_PAYMENT
                || order.getStatus() == OrderStatus.PLACED;

        if (!eligibleStatus || hasShippedOrDelivered) {
            throw new V1ApiException(HttpStatus.CONFLICT, "ORDER_NOT_CANCELLABLE",
                    "Order cannot be cancelled in its current state.");
        }

        Instant now = appClock.now();
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancellationReason(reason != null ? reason : "Cancelled by " + (isAdmin ? "administrator" : "customer"));
        order.setCancelledAt(now);
        order.setUpdatedAt(now);

        Set<Long> sellerUsers = new HashSet<>();
        for (OrderItem item : order.getOrderItems()) {
            item.setFulfilmentStatus(FulfilmentStatus.CANCELLED);
            item.setUpdatedAt(now);
            productRepository.restoreStock(item.getProduct().getProductId(), item.getQuantity());
            if (item.getStore() != null && item.getStore().getOwner() != null) {
                sellerUsers.add(item.getStore().getOwner().getUserId());
            }
        }

        Payment payment = order.getPayment();
        if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
            payment.setStatus(PaymentStatus.REFUND_PENDING);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
        }
        payment.setUpdatedAt(now);
        orderRepository.save(order);

        notificationService.notifyUser(
                order.getCustomer().getUserId(),
                "Order Cancelled (" + order.getPublicId() + ")",
                payment.getStatus() == PaymentStatus.REFUND_PENDING
                        ? "Order cancelled. Your payment is marked REFUND_PENDING."
                        : "Order " + order.getPublicId() + " has been cancelled and reserved stock restored.",
                "ORDER",
                order.getPublicId()
        );
        for (Long sellerUid : sellerUsers) {
            notificationService.notifyUser(
                    sellerUid,
                    "Order Cancelled (" + order.getPublicId() + ")",
                    "Order " + order.getPublicId() + " was cancelled before shipment.",
                    "ORDER",
                    order.getPublicId()
            );
        }

        auditService.record("ORDER_CANCELLED", "ORDER", order.getPublicId(), "SUCCESS",
                "paymentStatus=" + payment.getStatus());

        return mapFullOrder(order, isAdmin);
    }

    // E-05: PATCH /api/v1/orders/{orderId}/items/{itemId}
    @Transactional
    public Object updateItemFulfilment(String orderPublicId, String itemPublicId, String rawBody) {
        boolean isAdmin = authUtil.isAdmin();
        boolean isSeller = !isAdmin && authUtil.isSeller();
        if (!isAdmin && !isSeller) {
            throw new V1ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Customers are not permitted to update fulfilment status.");
        }

        validateOrderIdFormat(orderPublicId);
        validateItemIdFormat(itemPublicId);

        JsonNode body = jsonParser.parseObject(rawBody, Set.of("fulfilmentStatus"));
        if (!body.hasNonNull("fulfilmentStatus") || !body.get("fulfilmentStatus").isTextual()) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_FULFILMENT_STATUS",
                    "fulfilmentStatus must be PROCESSING, SHIPPED, or DELIVERED.");
        }
        String requestedText = body.get("fulfilmentStatus").asText();
        FulfilmentStatus targetStatus;
        if ("PROCESSING".equals(requestedText)) {
            targetStatus = FulfilmentStatus.PROCESSING;
        } else if ("SHIPPED".equals(requestedText)) {
            targetStatus = FulfilmentStatus.SHIPPED;
        } else if ("DELIVERED".equals(requestedText)) {
            targetStatus = FulfilmentStatus.DELIVERED;
        } else {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_FULFILMENT_STATUS",
                    "fulfilmentStatus must be PROCESSING, SHIPPED, or DELIVERED.");
        }

        expireOverduePendingOrders();

        Order order = orderRepository.findWithDetailsByPublicId(orderPublicId)
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found."));

        Long sellerStoreId = authUtil.loggedInStoreDbId();
        if (isSeller) {
            if (order.getStatus() == OrderStatus.PENDING_PAYMENT || sellerStoreId == null) {
                throw new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found.");
            }
            boolean hasAnyOwnItem = order.getOrderItems().stream()
                    .anyMatch(oi -> oi.getStore() != null && oi.getStore().getStoreId().equals(sellerStoreId));
            if (!hasAnyOwnItem) {
                throw new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found.");
            }
        }

        OrderItem targetItem = order.getOrderItems().stream()
                .filter(oi -> oi.getPublicId().equals(itemPublicId))
                .findFirst()
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_ITEM_NOT_FOUND",
                        "Order item not found."));

        if (isSeller && (targetItem.getStore() == null || !targetItem.getStore().getStoreId().equals(sellerStoreId))) {
            throw new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_ITEM_NOT_FOUND",
                    "Order item not found.");
        }

        if (order.getStatus() != OrderStatus.PLACED) {
            throw new V1ApiException(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION",
                    "Fulfilment transitions are only permitted when the order status is PLACED.");
        }

        FulfilmentStatus current = targetItem.getFulfilmentStatus();
        boolean validStep = (current == FulfilmentStatus.PENDING && targetStatus == FulfilmentStatus.PROCESSING)
                || (current == FulfilmentStatus.PROCESSING && targetStatus == FulfilmentStatus.SHIPPED)
                || (current == FulfilmentStatus.SHIPPED && targetStatus == FulfilmentStatus.DELIVERED);
        if (!validStep) {
            throw new V1ApiException(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION",
                    "Invalid fulfilment transition from " + current + " to " + targetStatus + ".");
        }

        Instant now = appClock.now();
        targetItem.setFulfilmentStatus(targetStatus);
        targetItem.setUpdatedAt(now);

        boolean allDelivered = order.getOrderItems().stream()
                .allMatch(oi -> oi.getFulfilmentStatus() == FulfilmentStatus.DELIVERED);
        if (allDelivered) {
            order.setStatus(OrderStatus.COMPLETED);
            if (order.getPayment().getMethod() == PaymentMethod.COD
                    && order.getPayment().getStatus() == PaymentStatus.PENDING) {
                order.getPayment().setStatus(PaymentStatus.SUCCEEDED);
                order.getPayment().setUpdatedAt(now);
            }
        }
        order.setUpdatedAt(now);
        orderRepository.save(order);

        notificationService.notifyUser(
                order.getCustomer().getUserId(),
                "Item Update (" + order.getPublicId() + ")",
                targetItem.getProductName() + " is now " + targetStatus.name() + ".",
                "FULFILMENT",
                order.getPublicId()
        );

        auditService.record("ITEM_FULFILMENT_UPDATED", "ORDER_ITEM", targetItem.getPublicId(), "SUCCESS",
                current + " -> " + targetStatus + " (orderStatus=" + order.getStatus() + ")");

        return isSeller ? mapSellerOrder(order, sellerStoreId) : mapFullOrder(order, true);
    }

    // E-06: POST /api/v1/orders/{orderId}/payment
    @Transactional
    public PaymentInitiationDto initiatePayment(String orderPublicId, String rawBody) {
        ensureCustomerOnlyRole();
        validateOrderIdFormat(orderPublicId);

        if (rawBody != null && !rawBody.isBlank()) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY",
                    "E-06 does not accept a request body or client-supplied payment amount.");
        }

        expireOverduePendingOrders();

        Order order = orderRepository.findWithDetailsByPublicId(orderPublicId)
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found."));

        if (!order.getCustomer().getUserId().equals(authUtil.loggedInUserId())) {
            throw new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found.");
        }

        Payment payment = order.getPayment();
        if (payment == null) {
            throw new V1ApiException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "Payment record not found.");
        }
        if (payment.getMethod() == PaymentMethod.COD) {
            throw new V1ApiException(HttpStatus.CONFLICT, "PAYMENT_NOT_APPLICABLE",
                    "Online card payment is not applicable for COD orders.");
        }
        if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
            throw new V1ApiException(HttpStatus.CONFLICT, "PAYMENT_ALREADY_COMPLETED",
                    "Payment for this order has already been completed.");
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new V1ApiException(HttpStatus.CONFLICT, "ORDER_NOT_PAYABLE",
                    "Order is not in a payable state.");
        }

        SandboxPaymentGatewayService.GatewaySessionResult session = gatewayService.initiateCardSession(order, payment);
        Instant now = appClock.now();
        payment.setStatus(PaymentStatus.PENDING);
        payment.setProvider(session.providerName());
        payment.setGatewayReference(session.gatewayReference());
        payment.setClientSecret(session.clientSecret());
        payment.setExpiresAt(order.getExpiresAt());
        payment.setUpdatedAt(now);
        paymentRepository.save(payment);

        auditService.record("PAYMENT_INITIATED", "ORDER", order.getPublicId(), "SUCCESS",
                "amount=" + StrictJsonParser.moneyString(order.getTotalAmount()) + " PKR");

        return new PaymentInitiationDto(
                order.getPublicId(),
                payment.getMethod().name(),
                payment.getStatus().name(),
                StrictJsonParser.moneyString(payment.getAmount()),
                payment.getCurrency(),
                payment.getClientSecret(),
                StrictJsonParser.utcIso(order.getExpiresAt()),
                StrictJsonParser.utcIso(payment.getUpdatedAt())
        );
    }

    // E-07: GET /api/v1/orders/{orderId}/payment
    @Transactional
    public PaymentDto getPaymentStatus(String orderPublicId) {
        boolean isAdmin = authUtil.isAdmin();
        if (!isAdmin && !authUtil.isCustomerOnly()) {
            throw new V1ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Sellers are not permitted to view payment information.");
        }

        validateOrderIdFormat(orderPublicId);
        expireOverduePendingOrders();

        Order order = orderRepository.findWithDetailsByPublicId(orderPublicId)
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found."));

        if (!isAdmin && !order.getCustomer().getUserId().equals(authUtil.loggedInUserId())) {
            throw new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found.");
        }

        Payment payment = order.getPayment();
        if (payment == null) {
            throw new V1ApiException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "Payment record not found.");
        }

        return new PaymentDto(
                order.getPublicId(),
                payment.getMethod().name(),
                payment.getStatus().name(),
                StrictJsonParser.moneyString(payment.getAmount()),
                payment.getCurrency(),
                StrictJsonParser.utcIso(payment.getUpdatedAt())
        );
    }

    // E-08: POST /api/v1/webhooks/payment-gateway
    @Transactional
    public EventAckDto processGatewayWebhook(String signatureHeader, String rawBody) {
        if (!gatewaySignatureUtil.verifySignature(rawBody, signatureHeader)) {
            auditService.recordNewTx("WEBHOOK_INVALID_SIGNATURE", "PAYMENT", "UNKNOWN", "DENIED",
                    "Rejected webhook due to missing or invalid X-Gateway-Signature");
            throw new V1ApiException(HttpStatus.UNAUTHORIZED, "INVALID_SIGNATURE",
                    "Invalid or missing gateway signature.");
        }

        JsonNode body = jsonParser.parseObject(rawBody,
                Set.of("eventId", "type", "orderId", "amount", "currency", "occurredAt"));

        String eventId = body.hasNonNull("eventId") && body.get("eventId").isTextual()
                ? body.get("eventId").asText().trim() : "";
        if (eventId.isEmpty() || eventId.length() > 100) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Invalid eventId.");
        }

        String eventType = body.hasNonNull("type") && body.get("type").isTextual()
                ? body.get("type").asText().trim() : "";
        if (!"payment.succeeded".equals(eventType) && !"payment.failed".equals(eventType)) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY",
                    "type must be payment.succeeded or payment.failed.");
        }

        String orderId = body.hasNonNull("orderId") && body.get("orderId").isTextual()
                ? body.get("orderId").asText().trim() : "";
        if (!ORDER_ID_PATTERN.matcher(orderId).matches()) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Invalid orderId.");
        }

        String amountText = body.hasNonNull("amount") && body.get("amount").isTextual()
                ? body.get("amount").asText().trim() : "";
        if (!amountText.matches("^[0-9]+\\.[0-9]{2}$")) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY",
                    "amount must be a two-decimal string.");
        }
        BigDecimal eventAmount = new BigDecimal(amountText).setScale(2, RoundingMode.HALF_UP);

        String currency = body.hasNonNull("currency") && body.get("currency").isTextual()
                ? body.get("currency").asText().trim() : "";
        if (!AppConstants.CURRENCY_PKR.equals(currency)) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "AMOUNT_MISMATCH",
                    "Payment currency must be PKR.");
        }

        Instant occurredAt = null;
        if (body.hasNonNull("occurredAt") && body.get("occurredAt").isTextual()) {
            try {
                occurredAt = Instant.parse(body.get("occurredAt").asText().trim());
            } catch (Exception e) {
                throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Invalid occurredAt timestamp.");
            }
        }

        Optional<GatewayEvent> existingEvent = gatewayEventRepository.findByEventId(eventId);
        if (existingEvent.isPresent()) {
            return new EventAckDto(eventId, GatewayProcessingResult.DUPLICATE.name());
        }

        expireOverduePendingOrders();

        Order order = orderRepository.findWithDetailsByPublicId(orderId)
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found."));

        if (order.getTotalAmount().compareTo(eventAmount) != 0) {
            auditService.recordNewTx("WEBHOOK_AMOUNT_MISMATCH", "ORDER", order.getPublicId(), "DENIED",
                    "expected=" + StrictJsonParser.moneyString(order.getTotalAmount()) + " got=" + amountText);
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "AMOUNT_MISMATCH",
                    "Gateway payment amount does not match the stored order total.");
        }

        Payment payment = order.getPayment();
        Instant now = appClock.now();
        GatewayProcessingResult result;

        if ("payment.succeeded".equals(eventType)) {
            if (order.getStatus() == OrderStatus.CANCELLED) {
                payment.setStatus(PaymentStatus.REFUND_PENDING);
                payment.setUpdatedAt(now);
                result = GatewayProcessingResult.RECORDED;
                notificationService.notifyUser(
                        order.getCustomer().getUserId(),
                        "Late Payment Recorded (" + order.getPublicId() + ")",
                        "Payment succeeded after cancellation; marked REFUND_PENDING for support processing.",
                        "PAYMENT",
                        order.getPublicId()
                );
            } else if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
                result = GatewayProcessingResult.IGNORED;
            } else {
                payment.setStatus(PaymentStatus.SUCCEEDED);
                payment.setUpdatedAt(now);
                order.setStatus(OrderStatus.PLACED);
                order.setUpdatedAt(now);
                result = GatewayProcessingResult.RECORDED;

                notificationService.notifyUser(
                        order.getCustomer().getUserId(),
                        "Payment Confirmed (" + order.getPublicId() + ")",
                        "Your PKR " + StrictJsonParser.moneyString(order.getTotalAmount()) + " card payment succeeded. Order is now PLACED.",
                        "PAYMENT",
                        order.getPublicId()
                );
                Set<Long> sellerUsers = new HashSet<>();
                for (OrderItem oi : order.getOrderItems()) {
                    if (oi.getStore() != null && oi.getStore().getOwner() != null) {
                        sellerUsers.add(oi.getStore().getOwner().getUserId());
                    }
                }
                for (Long sellerUid : sellerUsers) {
                    notificationService.notifyUser(
                            sellerUid,
                            "New Paid Order (" + order.getPublicId() + ")",
                            "Order " + order.getPublicId() + " is paid and ready for fulfilment.",
                            "ORDER",
                            order.getPublicId()
                    );
                }
            }
        } else {
            if (payment.getStatus() == PaymentStatus.SUCCEEDED || order.getStatus() == OrderStatus.CANCELLED) {
                result = GatewayProcessingResult.IGNORED;
            } else {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setUpdatedAt(now);
                order.setUpdatedAt(now);
                result = GatewayProcessingResult.RECORDED;
                notificationService.notifyUser(
                        order.getCustomer().getUserId(),
                        "Payment Failed (" + order.getPublicId() + ")",
                        "Your card payment failed. You can retry payment before the 30-minute window expires.",
                        "PAYMENT",
                        order.getPublicId()
                );
            }
        }

        orderRepository.save(order);

        GatewayEvent ge = new GatewayEvent();
        ge.setEventId(eventId);
        ge.setEventType(eventType);
        ge.setOrderPublicId(order.getPublicId());
        ge.setAmount(eventAmount);
        ge.setCurrency(currency);
        ge.setOccurredAt(occurredAt);
        ge.setProcessingResult(result);
        ge.setReceivedAt(now);
        gatewayEventRepository.save(ge);

        auditService.record("WEBHOOK_EVENT_" + result.name(), "ORDER", order.getPublicId(), "SUCCESS",
                "eventId=" + eventId + " type=" + eventType + " paymentStatus=" + payment.getStatus());

        return new EventAckDto(eventId, result.name());
    }
}
