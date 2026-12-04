package com.fgc.app.shipping;

import org.springframework.stereotype.Service;

import com.fgc.app.shipping.persistence.ShipmentEntity;
import com.fgc.app.shipping.persistence.ShipmentRepository;

/**
 * One label per order. A second call returns the tracking number already bought.
 */
@Service
public class Carrier {

	private final ShipmentRepository shipments;

	public Carrier(ShipmentRepository shipments) {
		this.shipments = shipments;
	}

	public String label(String orderId, String speed, Destination destination) {
		require(destination);
		return shipments.findById(orderId).map(ShipmentEntity::getTrackingNumber).orElseGet(() -> {
			String tracking = "CS" + orderId.replace("-", "").substring(0, 16).toUpperCase();
			shipments.save(new ShipmentEntity(orderId, speed, tracking, destination.name(), destination.line1(),
					destination.city(), destination.region(), destination.postalCode()));
			return tracking;
		});
	}

	private static void require(Destination destination) {
		if (destination == null || blank(destination.name()) || blank(destination.line1()) || blank(destination.city())
				|| blank(destination.region()) || blank(destination.postalCode())) {
			throw new IllegalArgumentException("A ship-to address is required");
		}
	}

	private static boolean blank(String value) {
		return value == null || value.isBlank();
	}

}
