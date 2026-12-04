package com.fgc.app.common;

/** The acquirer returned requires_action. Stock is not reserved until the webhook. */
public class ActionRequiredException extends RuntimeException {

	private final String chargeId;

	public ActionRequiredException(String chargeId) {
		super("The card needs authentication");
		this.chargeId = chargeId;
	}

	public String chargeId() {
		return chargeId;
	}

}
