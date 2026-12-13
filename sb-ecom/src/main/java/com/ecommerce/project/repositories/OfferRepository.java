package com.ecommerce.project.repositories;

import com.ecommerce.project.model.Offer;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OfferRepository extends JpaRepository<Offer, Long> {
    @EntityGraph(attributePaths = {"product", "store", "buyer"})
    Optional<Offer> findWithDetailsByPublicId(String publicId);

    @EntityGraph(attributePaths = {"product", "store", "buyer"})
    List<Offer> findByBuyerUserIdOrderByCreatedAtDesc(Long buyerUserId);

    @EntityGraph(attributePaths = {"product", "store", "buyer"})
    List<Offer> findByStoreStoreIdOrderByCreatedAtDesc(Long storeId);
}
