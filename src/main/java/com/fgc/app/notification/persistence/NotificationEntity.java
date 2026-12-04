package com.fgc.app.notification.persistence;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "notification_delivery")
@IdClass(NotificationId.class)
public class NotificationEntity {

	@Id
	@Column(name = "order_id", length = 36)
	private String orderId;

	@Id
	@Column(length = 8)
	private String channel;

	@Id
	@Column(length = 32)
	private String kind;

	@Column(length = 200)
	private String destination;

	@JdbcTypeCode(SqlTypes.LONGVARCHAR)
	@Column(columnDefinition = "text")
	private String body;

	protected NotificationEntity() {
	}

	public NotificationEntity(String orderId, String channel, String kind, String destination, String body) {
		this.orderId = orderId;
		this.channel = channel;
		this.kind = kind;
		this.destination = destination;
		this.body = body;
	}

	public String getOrderId() {
		return orderId;
	}

}
