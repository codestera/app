package com.fgc.app.order;

/** A checkout. {@code replayed} means this request returned the order already placed for that key. */
public record PlaceResult(Order order, boolean replayed) {
}
