package com.fgc.app.shipping.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "shipment")
public class ShipmentEntity {

	@Id
	@Column(name = "order_id", length = 36)
	private String orderId;

	@Column(length = 16)
	private String speed;

	@Column(name = "tracking_number", length = 32)
	private String trackingNumber;

	@Column(name = "recipient_name", length = 200)
	private String recipientName;

	@Column(length = 200)
	private String line1;

	@Column(length = 100)
	private String city;

	@Column(length = 100)
	private String region;

	@Column(name = "postal_code", length = 20)
	private String postalCode;

	protected ShipmentEntity() {
	}

	public ShipmentEntity(String orderId, String speed, String trackingNumber, String recipientName, String line1,
			String city, String region, String postalCode) {
		this.orderId = orderId;
		this.speed = speed;
		this.trackingNumber = trackingNumber;
		this.recipientName = recipientName;
		this.line1 = line1;
		this.city = city;
		this.region = region;
		this.postalCode = postalCode;
	}

	public String getTrackingNumber() {
		return trackingNumber;
	}

}
