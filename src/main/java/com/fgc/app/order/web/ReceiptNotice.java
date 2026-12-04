package com.fgc.app.order.web;

import com.fgc.app.order.MailRoom;

public record ReceiptNotice(String orderId, boolean sent, String receipt, boolean emailSent, boolean smsSent) {

	public static ReceiptNotice from(MailRoom.SentMail mail) {
		return new ReceiptNotice(mail.order().id(), mail.order().receiptSent(), mail.order().receipt(), mail.email(),
				mail.sms());
	}

}
