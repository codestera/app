package com.fgc.app.order.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthorizationCancelRepository extends JpaRepository<AuthorizationCancelEntity, String> {

	Optional<AuthorizationCancelEntity> findFirstByCancelledAtIsNullOrderByRequestedAtAsc();

}
