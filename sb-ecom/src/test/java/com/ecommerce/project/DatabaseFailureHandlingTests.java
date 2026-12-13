package com.ecommerce.project;

import com.ecommerce.project.repositories.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

class DatabaseFailureHandlingTests extends BaseV1IntegrationTest {

    @MockitoSpyBean
    private OrderRepository spyOrderRepository;

    @Test
    @SuppressWarnings("unchecked")
    void tc58_databaseFailureReturnsGeneric500WithoutLeakingInternals() throws Exception {
        String cust1 = signIn("cust1", "Cust1@2026");

        doThrow(new DataAccessResourceFailureException(
                "FATAL PostgreSQL connection refused on SELECT * FROM orders WHERE order_id = 'secret'"))
                .when(spyOrderRepository).findAll(any(Specification.class), any(Pageable.class));

        doThrow(new DataAccessResourceFailureException(
                "FATAL PostgreSQL JDBC org.hibernate SQL exception on table orders"))
                .when(spyOrderRepository).findWithDetailsByPublicId(anyString());

        HttpResult listFail = request("GET", "/api/v1/orders", cust1, null, null);
        assertV1Error(listFail, 500, "INTERNAL_ERROR");
        assertFalse(listFail.body().toLowerCase().contains("postgresql"));
        assertFalse(listFail.body().toLowerCase().contains("select"));
        assertFalse(listFail.body().toLowerCase().contains("hibernate"));

        HttpResult detailFail = request("GET", "/api/v1/orders/ORD-1001", cust1, null, null);
        assertV1Error(detailFail, 500, "INTERNAL_ERROR");
        assertFalse(detailFail.body().toLowerCase().contains("postgresql"));
        assertFalse(detailFail.body().toLowerCase().contains("jdbc"));
        assertFalse(detailFail.json().get("error").get("requestId").asText().isBlank());

        recordTc("TC-58", "PASS", "500 INTERNAL_ERROR returned safely on DB failure for E-02 & E-03 with requestId & no SQL leakage");
    }
}
