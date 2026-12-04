package com.fgc.app.shop.web;

import java.util.List;
import java.util.Map;

public record ShopSnapshot(int productCount, int categoryCount, int tagCount, String assortmentValue, String stockValue,
		List<String> categories, List<String> tags, List<String> recentlyViewed, Map<String, Integer> stock,
		int knownCustomers, int waitingToShip, int waitingReceipts) {
}
