package com.fgc.app.order.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PendingCheckoutRepository extends JpaRepository<PendingCheckoutEntity, String> {
}
