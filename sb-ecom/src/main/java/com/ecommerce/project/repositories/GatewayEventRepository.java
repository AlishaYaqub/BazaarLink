package com.ecommerce.project.repositories;

import com.ecommerce.project.model.GatewayEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface GatewayEventRepository extends JpaRepository<GatewayEvent, Long> {
    Optional<GatewayEvent> findByEventId(String eventId);
    boolean existsByEventId(String eventId);
}
