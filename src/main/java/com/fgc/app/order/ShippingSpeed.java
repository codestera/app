package com.fgc.app.order;

public enum ShippingSpeed {

	STANDARD(1),
	EXPRESS(2);

	private final int dockRank;

	ShippingSpeed(int dockRank) {
		this.dockRank = dockRank;
	}

	/** Higher rank is packed first. */
	public int dockRank() {
		return dockRank;
	}

}
