package com.ecommerce.project.repositories;

import com.ecommerce.project.model.SellerStore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SellerStoreRepository extends JpaRepository<SellerStore, Long> {
    Optional<SellerStore> findByPublicId(String publicId);
    Optional<SellerStore> findByOwnerUserId(Long ownerUserId);
    boolean existsByPublicId(String publicId);
}
