package com.ecommerce.project.service;

import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IdGeneratorService {

    @PersistenceContext
    private EntityManager entityManager;

    private void ensureSequence(String seqName, long startValue) {
        entityManager.createNativeQuery(
                "CREATE SEQUENCE IF NOT EXISTS " + seqName + " START WITH " + startValue + " INCREMENT BY 1"
        ).executeUpdate();
    }

    @Transactional
    public void ensureAllSequences() {
        ensureSequence("seq_order_public", 2001L);
        ensureSequence("seq_item_public", 2001L);
        ensureSequence("seq_address_public", 2001L);
        ensureSequence("seq_product_public", 2001L);
        ensureSequence("seq_store_public", 2001L);
        ensureSequence("seq_user_public", 2001L);
        ensureSequence("seq_offer_public", 2001L);
    }

    private long nextVal(String seqName, long startFallback) {
        ensureSequence(seqName, startFallback);
        Object val = entityManager.createNativeQuery("SELECT nextval('" + seqName + "')").getSingleResult();
        return ((Number) val).longValue();
    }

    @Transactional
    public String nextOrderId() {
        return "ORD-" + nextVal("seq_order_public", 2001L);
    }

    @Transactional
    public String nextOrderItemId() {
        return "ITM-" + nextVal("seq_item_public", 2001L);
    }

    @Transactional
    public String nextAddressId() {
        return "ADR-" + nextVal("seq_address_public", 2001L);
    }

    @Transactional
    public String nextProductId() {
        return "PRD-" + nextVal("seq_product_public", 2001L);
    }

    @Transactional
    public String nextStoreId() {
        return "STR-" + nextVal("seq_store_public", 2001L);
    }

    @Transactional
    public String nextUserId() {
        return "USR-" + nextVal("seq_user_public", 2001L);
    }

    @Transactional
    public String nextOfferId() {
        return "OFR-" + nextVal("seq_offer_public", 2001L);
    }
}
