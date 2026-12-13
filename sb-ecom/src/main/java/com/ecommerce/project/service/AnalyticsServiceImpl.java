package com.ecommerce.project.service;

import com.ecommerce.project.model.AppRole;
import com.ecommerce.project.model.OrderStatus;
import com.ecommerce.project.model.PaymentStatus;
import com.ecommerce.project.payload.AnalyticsResponse;
import com.ecommerce.project.repositories.OrderRepository;
import com.ecommerce.project.repositories.ProductRepository;
import com.ecommerce.project.repositories.SellerStoreRepository;
import com.ecommerce.project.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SellerStoreRepository sellerStoreRepository;

    @Override
    @Transactional(readOnly = true)
    public AnalyticsResponse getAnalyticsData() {
        AnalyticsResponse response = new AnalyticsResponse();
        long productCount = productRepository.count();
        long totalOrders = orderRepository.count();
        BigDecimal totalRevenue = orderRepository.getTotalRevenue();
        if (totalRevenue == null) totalRevenue = BigDecimal.ZERO;
        long totalUsers = userRepository.count();
        long totalSellers = sellerStoreRepository.count();
        long pendingPayments = orderRepository.countByStatus(OrderStatus.PENDING_PAYMENT);
        long completedOrders = orderRepository.countByStatus(OrderStatus.COMPLETED);

        response.setProductCount(String.valueOf(productCount));
        response.setTotalOrders(String.valueOf(totalOrders));
        response.setTotalRevenue(totalRevenue.setScale(2, RoundingMode.HALF_UP).toPlainString());
        response.setTotalUsers(String.valueOf(totalUsers));
        response.setTotalSellers(String.valueOf(totalSellers));
        response.setPendingPayments(String.valueOf(pendingPayments));
        response.setCompletedOrders(String.valueOf(completedOrders));
        response.setCurrency("PKR");
        return response;
    }
}
