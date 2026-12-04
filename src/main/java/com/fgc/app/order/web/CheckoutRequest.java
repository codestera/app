package com.fgc.app.order.web;

import com.fgc.app.order.ShippingSpeed;

public record CheckoutRequest(String cartId, String email, ShippingSpeed speed, String paymentToken, String phone,
		ShipTo shipTo) {

	public record ShipTo(String name, String line1, String city, String region, String postalCode) {
	}

}
