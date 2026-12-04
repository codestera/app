package com.fgc.app.order.web;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fgc.app.common.NotFoundException;
import com.fgc.app.order.AuthorizationCancels;
import com.fgc.app.order.MailRoom;
import com.fgc.app.order.Warehouse;

@RestController
@RequestMapping("/api")
public class FulfillmentController {

	private final Warehouse warehouse;
	private final MailRoom mailRoom;
	private final AuthorizationCancels cancels;

	public FulfillmentController(Warehouse warehouse, MailRoom mailRoom, AuthorizationCancels cancels) {
		this.warehouse = warehouse;
		this.mailRoom = mailRoom;
		this.cancels = cancels;
	}

	@PostMapping("/fulfillment/next")
	public ShipmentResponse shipNext() {
		return warehouse.shipNext().map(ShipmentResponse::from)
				.orElseThrow(() -> new NotFoundException("Nothing is waiting to ship"));
	}

	@PostMapping("/outbox/next")
	public ReceiptNotice sendNext() {
		return mailRoom.sendNext().map(ReceiptNotice::from)
				.orElseThrow(() -> new NotFoundException("No confirmation email is waiting"));
	}

	@PostMapping("/cancellations/next")
	public CancellationNotice cancelNext() {
		return cancels.drainNext().map(CancellationNotice::new)
				.orElseThrow(() -> new NotFoundException("No authorization is waiting to cancel"));
	}

}
