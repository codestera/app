package com.fgc.app.catalog;

import java.util.Iterator;

/** A shelf you can walk. Extends {@link Iterable} so size and iteration travel together. */
public interface CatalogView<T extends Product> extends Iterable<T> {

	int size();

	default boolean empty() {
		return size() == 0;
	}

	@Override
	Iterator<T> iterator();

}
