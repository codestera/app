package com.fgc.app.payment;

import com.fgc.app.money.Money;

/** A card authorization. Capture and a second authorize with the same key return this same charge. */
public record Charge(String id, String status, Money amount) {
}
