package com.fgc.app.cart.web;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fgc.app.cart.CartService;
import com.fgc.app.catalog.CatalogService;
import com.fgc.app.common.ShopperAttempts;
import com.fgc.app.pricing.PriceEngine;

@RestController
@RequestMapping("/api/carts")
public class CartController {

	private final CartService carts;
	private final CatalogService catalog;
	private final PriceEngine prices;
	private final ShopperAttempts attempts;

	public CartController(CartService carts, CatalogService catalog, PriceEngine prices, ShopperAttempts attempts) {
		this.carts = carts;
		this.catalog = catalog;
		this.prices = prices;
		this.attempts = attempts;
	}

	@PostMapping
	public ResponseEntity<CartResponse> create(@AuthenticationPrincipal OidcUser shopper) {
		pace(shopper);
		CartResponse cart = view(carts.create().id());
		return ResponseEntity.created(URI.create("/api/carts/" + cart.id())).body(cart);
	}

	@GetMapping("/{id}")
	public CartResponse cart(@PathVariable String id) {
		return view(id);
	}

	@PostMapping("/{id}/items")
	public CartResponse add(@PathVariable String id, @RequestBody AddItemRequest request,
			@AuthenticationPrincipal OidcUser shopper) {
		pace(shopper);
		if (request == null) {
			throw new IllegalArgumentException("Item is required");
		}
		carts.add(id, request.sku(), request.quantity());
		return view(id);
	}

	@PostMapping("/{id}/undo")
	public CartResponse undo(@PathVariable String id, @AuthenticationPrincipal OidcUser shopper) {
		pace(shopper);
		carts.undo(id);
		return view(id);
	}

	private void pace(OidcUser shopper) {
		if (shopper == null || shopper.getEmail() == null || shopper.getEmail().isBlank()) {
			throw new IllegalArgumentException("Sign in before using a cart");
		}
		attempts.cartWrite(shopper.getEmail());
	}

	private CartResponse view(String id) {
		return CartResponse.from(carts.require(id), catalog, prices);
	}

}
