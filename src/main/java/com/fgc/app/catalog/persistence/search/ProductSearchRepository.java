package com.fgc.app.catalog.persistence.search;

import java.util.List;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface ProductSearchRepository extends ElasticsearchRepository<ProductDocument, String> {

	List<ProductDocument> findByNameContaining(String name);

}
