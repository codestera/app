package com.fgc.app.customer.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "customer_account")
public class CustomerEntity {

	@Id
	private String email;

	protected CustomerEntity() {
	}

	public CustomerEntity(String email) {
		this.email = email;
	}

	public String getEmail() {
		return email;
	}

}
