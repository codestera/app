package com.fgc.app.inventory.persistence;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

public interface StockRepository extends JpaRepository<StockEntity, StockId> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
	@Query("select s from StockEntity s where s.sku = :sku and s.quantity > 0 order by s.bucket")
	List<StockEntity> lockFree(String sku);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from StockEntity s where s.sku = :sku order by s.bucket")
	List<StockEntity> lockAll(String sku);

	@Query("select coalesce(sum(s.quantity), 0) from StockEntity s where s.sku = :sku")
	long onHand(String sku);

	@Modifying
	@Query("delete from StockEntity s where s.sku = :sku")
	void deleteBySku(String sku);

}
