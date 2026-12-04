package com.fgc.app.notification.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<NotificationEntity, NotificationId> {

	long countByOrderIdAndChannel(String orderId, String channel);

}
