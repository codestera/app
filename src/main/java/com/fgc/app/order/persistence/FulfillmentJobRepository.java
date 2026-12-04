package com.fgc.app.order.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface FulfillmentJobRepository extends JpaRepository<FulfillmentJobEntity, String> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select j from FulfillmentJobEntity j where j.shipped = false and j.blocked = false")
	List<FulfillmentJobEntity> lockUnshipped();

	long countByShippedFalseAndBlockedFalse();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select j from FulfillmentJobEntity j where j.orderId = :id")
	Optional<FulfillmentJobEntity> lockById(String id);

}
