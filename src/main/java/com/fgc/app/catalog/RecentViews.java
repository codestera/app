package com.fgc.app.catalog;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;

import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpSession;

/** Recently viewed skus for this browser session. The session itself is stored in Redis. */
@Component
public class RecentViews {

	static final String ATTRIBUTE = "corner-shelf.recent";
	private static final int MAX_RECENT = 5;

	public void remember(HttpSession session, String sku) {
		LinkedHashSet<String> skus = load(session);
		skus.remove(sku);
		skus.add(sku);
		while (skus.size() > MAX_RECENT) {
			Iterator<String> iterator = skus.iterator();
			iterator.next();
			iterator.remove();
		}
		session.setAttribute(ATTRIBUTE, skus);
	}

	public List<String> list(HttpSession session) {
		return List.copyOf(load(session));
	}

	private LinkedHashSet<String> load(HttpSession session) {
		Object stored = session.getAttribute(ATTRIBUTE);
		if (stored instanceof LinkedHashSet<?> skus) {
			LinkedHashSet<String> copy = new LinkedHashSet<>();
			for (Object sku : skus) {
				copy.add(String.valueOf(sku));
			}
			return copy;
		}
		return new LinkedHashSet<>();
	}

}
