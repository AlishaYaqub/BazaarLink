package com.ecommerce.project.service;

import com.ecommerce.project.config.AppClock;
import com.ecommerce.project.model.*;
import com.ecommerce.project.repositories.OrderRepository;
import com.ecommerce.project.repositories.PaymentRepository;
import com.ecommerce.project.repositories.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Handles 30-minute unpaid CARD order expiry in an isolated REQUIRES_NEW transaction (BR-13)
 * so expiry state changes and stock restorations persist even when the caller later fails with 409 ORDER_NOT_PAYABLE.
 */
@Service
public class OrderExpiryService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private AuditService auditService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private AppClock appClock;

    @Value("${app.gateway.payment-window-minutes:30}")
    private int paymentWindowMinutes;

    @Value("${app.scheduler.expiry-enabled:true}")
    private boolean expirySchedulerEnabled;

    @Scheduled(fixedDelay = 30000)
    @Transactional
    public void scheduledExpirePendingOrders() {
        if (!expirySchedulerEnabled) {
            return;
        }
        expireOverduePendingOrders();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void expireOverduePendingOrders() {
        Instant now = appClock.now();
        List<Order> overdue = orderRepository.findByStatusAndExpiresAtBefore(OrderStatus.PENDING_PAYMENT, now);
        for (Order order : overdue) {
            expireSingleOrder(order, now);
        }
    }

    private void expireSingleOrder(Order order, Instant now) {
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            return;
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancellationReason("Card payment window expired after " + paymentWindowMinutes + " minutes.");
        order.setCancelledAt(now);
        order.setUpdatedAt(now);

        for (OrderItem item : order.getOrderItems()) {
            if (item.getFulfilmentStatus() != FulfilmentStatus.CANCELLED) {
                item.setFulfilmentStatus(FulfilmentStatus.CANCELLED);
                item.setUpdatedAt(now);
                productRepository.restoreStock(item.getProduct().getProductId(), item.getQuantity());
            }
        }
        Payment payment = order.getPayment();
        if (payment != null && payment.getStatus() == PaymentStatus.PENDING) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setUpdatedAt(now);
            paymentRepository.save(payment);
        }
        orderRepository.save(order);
        auditService.record("ORDER_EXPIRED", "ORDER", order.getPublicId(), "SUCCESS",
                "Expired unpaid CARD order and restored stock");
        notificationService.notifyUser(
                order.getCustomer().getUserId(),
                "Order Expired",
                "Order " + order.getPublicId() + " expired because card payment was not completed within 30 minutes.",
                "ORDER",
                order.getPublicId()
        );
    }
}
