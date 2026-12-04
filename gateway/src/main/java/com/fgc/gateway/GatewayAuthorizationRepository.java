package com.fgc.gateway;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface GatewayAuthorizationRepository extends JpaRepository<GatewayAuthorization, String> {

	Optional<GatewayAuthorization> findByIdempotencyKey(String idempotencyKey);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from GatewayAuthorization a where a.id = :id")
	Optional<GatewayAuthorization> lock(String id);

}
