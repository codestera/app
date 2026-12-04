package com.fgc.app.notification;

import org.springframework.stereotype.Service;

import com.fgc.app.notification.persistence.NotificationEntity;
import com.fgc.app.notification.persistence.NotificationId;
import com.fgc.app.notification.persistence.NotificationRepository;

/**
 * Email, and SMS when the shopper left a phone number. The primary key is the
 * order, the channel, and the kind, so a second dispatch does not send again.
 */
@Service
public class Notices {

	private final NotificationRepository deliveries;

	public Notices(NotificationRepository deliveries) {
		this.deliveries = deliveries;
	}

	public void send(String orderId, String kind, String email, String phone, String body) {
		deliver(orderId, "EMAIL", kind, email, body);
		if (phone != null && !phone.isBlank()) {
			deliver(orderId, "SMS", kind, phone, body);
		}
	}

	private void deliver(String orderId, String channel, String kind, String destination, String body) {
		NotificationId id = new NotificationId(orderId, channel, kind);
		if (deliveries.existsById(id)) {
			return;
		}
		deliveries.save(new NotificationEntity(orderId, channel, kind, destination, body));
	}

}
