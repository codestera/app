package com.fgc.app.order.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface OutboxRepository extends JpaRepository<OutboxEntity, String> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select o from OutboxEntity o where o.sent = false order by o.sequenceNo, o.orderId")
	List<OutboxEntity> lockUnsent();

	long countBySentFalse();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select o from OutboxEntity o where o.orderId = :id")
	Optional<OutboxEntity> lockById(String id);

}
