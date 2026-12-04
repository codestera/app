package com.fgc.app.order.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface OrderRepository extends JpaRepository<OrderEntity, String> {

	@Query("select o from OrderEntity o order by o.placedAt")
	List<OrderEntity> placedOldestFirst();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select o from OrderEntity o where o.id = :id")
	Optional<OrderEntity> lock(String id);

}
