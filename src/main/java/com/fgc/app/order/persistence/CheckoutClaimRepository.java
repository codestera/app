package com.fgc.app.order.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CheckoutClaimRepository extends JpaRepository<CheckoutClaimEntity, CheckoutClaimId> {

	Optional<CheckoutClaimEntity> findByEmailAndIdempotencyKey(String email, String idempotencyKey);

	Optional<CheckoutClaimEntity> findByOrderId(String orderId);

}
