package com.fgc.app.order.persistence;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderLineRepository extends JpaRepository<OrderLineEntity, OrderLineId> {

	List<OrderLineEntity> findByOrderIdOrderByLineNo(String orderId);

	List<OrderLineEntity> findByOrderIdInOrderByOrderIdAscLineNoAsc(Collection<String> orderIds);

}
