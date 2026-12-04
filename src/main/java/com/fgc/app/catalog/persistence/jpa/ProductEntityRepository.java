package com.fgc.app.catalog.persistence.jpa;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductEntityRepository extends JpaRepository<ProductEntity, String> {

	@Query("select b from BookEntity b order by b.sku")
	List<BookEntity> books();

	@Query("select b from BookEntity b where lower(b.author) = lower(:author) order by b.sku")
	List<BookEntity> booksByAuthor(String author);

	@Query("select g from GadgetEntity g order by g.sku")
	List<GadgetEntity> gadgets();

	@Query("select c from GiftCardEntity c order by c.name")
	List<GiftCardEntity> giftCards();

	@Query("select p from ProductEntity p where p.name >= :from order by p.name")
	List<ProductEntity> browseFrom(String from);

}
