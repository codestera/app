package com.fgc.app.pricing.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fgc.app.pricing.Deals;

@RestController
@RequestMapping("/api/deals")
public class DealController {

	private final Deals deals;

	public DealController(Deals deals) {
		this.deals = deals;
	}

	@GetMapping("/books")
	public DealResponse bestBook() {
		return DealResponse.from(deals.bestBook());
	}

	@GetMapping("/gadgets")
	public DealResponse bestGadget() {
		return DealResponse.from(deals.bestGadget());
	}

}
