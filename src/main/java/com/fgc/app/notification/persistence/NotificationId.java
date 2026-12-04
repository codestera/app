package com.fgc.app.notification.persistence;

import java.io.Serializable;
import java.util.Objects;

public class NotificationId implements Serializable {

	private String orderId;

	private String channel;

	private String kind;

	public NotificationId() {
	}

	public NotificationId(String orderId, String channel, String kind) {
		this.orderId = orderId;
		this.channel = channel;
		this.kind = kind;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof NotificationId that)) {
			return false;
		}
		return Objects.equals(orderId, that.orderId) && Objects.equals(channel, that.channel) && Objects.equals(kind, that.kind);
	}

	@Override
	public int hashCode() {
		return Objects.hash(orderId, channel, kind);
	}

}
