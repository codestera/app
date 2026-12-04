package com.fgc.app.order;

/** Where the parcel goes. The phone is optional and is the SMS destination. */
public record ShipAddress(String name, String line1, String city, String region, String postalCode, String phone) {

	public ShipAddress {
		require(name, "Ship-to name is required");
		require(line1, "Ship-to street is required");
		require(city, "Ship-to city is required");
		require(region, "Ship-to region is required");
		require(postalCode, "Ship-to postal code is required");
		if (phone != null && !phone.isBlank()) {
			String digits = phone.trim();
			if (digits.length() < 8 || digits.length() > 20) {
				throw new IllegalArgumentException("Phone number looks wrong");
			}
			phone = digits;
		}
		else {
			phone = null;
		}
	}

	private static void require(String value, String message) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(message);
		}
	}

}
