package com.fgc.app.orderflow;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

/** Ships one order. A retry must leave the same rows it left the first time. */
@ActivityInterface
public interface OrderActivities {

	@ActivityMethod
	void ship(String orderId);

}
