package com.fgc.app.customer;

import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.fgc.app.customer.persistence.CustomerEntity;
import com.fgc.app.customer.persistence.CustomerRepository;

/** Guest emails that have signed in or checked out. The row is the record. */
@Service
public class CustomerDirectory {

	private final CustomerRepository customers;

	public CustomerDirectory(CustomerRepository customers) {
		this.customers = customers;
	}

	public String remember(String email) {
		String normalized = normalize(email);
		if (!customers.existsById(normalized)) {
			try {
				customers.saveAndFlush(new CustomerEntity(normalized));
			}
			catch (DataIntegrityViolationException alreadyStored) {
				return normalized;
			}
		}
		return normalized;
	}

	public int size() {
		return Math.toIntExact(customers.count());
	}

	public String normalize(String email) {
		if (email == null) {
			throw new IllegalArgumentException("Email is required");
		}
		String value = email.trim().toLowerCase(Locale.ROOT);
		int at = value.indexOf('@');
		if (at <= 0 || at != value.lastIndexOf('@') || at == value.length() - 1 || value.indexOf(' ') >= 0) {
			throw new IllegalArgumentException("Email must look like name@example.com");
		}
		return value;
	}

}
