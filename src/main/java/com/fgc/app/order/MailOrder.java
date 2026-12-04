package com.fgc.app.order;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Optional;
import java.util.Queue;

/** Oldest unsent confirmation first. Built for one send call. */
public final class MailOrder {

	private MailOrder() {
	}

	public static Optional<String> next(List<String> oldestFirst) {
		Queue<String> pending = new ArrayDeque<>(oldestFirst);
		return Optional.ofNullable(pending.poll());
	}

}
