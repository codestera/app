package com.fgc.app.order;

import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.fgc.app.order.persistence.AuthorizationCancelEntity;
import com.fgc.app.order.persistence.AuthorizationCancelRepository;
import com.fgc.app.payment.CardCharges;

/**
 * Remembers an authorization that has no committed order, then calls cancel
 * with the key {@code cancel:{chargeId}}. The HTTP call is outside the
 * transaction that inserts the row.
 */
@Service
public class AuthorizationCancels {

	private final AuthorizationCancelRepository cancels;
	private final CardCharges charges;
	private final TransactionTemplate transactions;

	public AuthorizationCancels(AuthorizationCancelRepository cancels, CardCharges charges,
			PlatformTransactionManager transactions) {
		this.cancels = cancels;
		this.charges = charges;
		this.transactions = new TransactionTemplate(transactions);
	}

	public void release(String chargeId) {
		transactions.executeWithoutResult(status -> {
			if (!cancels.existsById(chargeId)) {
				cancels.save(new AuthorizationCancelEntity(chargeId, Instant.now()));
			}
		});
		try {
			charges.cancel(chargeId);
		}
		catch (RuntimeException _) {
			return;
		}
		markCancelled(chargeId);
	}

	public Optional<String> drainNext() {
		String chargeId = transactions.execute(status -> cancels.findFirstByCancelledAtIsNullOrderByRequestedAtAsc()
				.map(AuthorizationCancelEntity::getChargeId)
				.orElse(null));
		if (chargeId == null) {
			return Optional.empty();
		}
		charges.cancel(chargeId);
		markCancelled(chargeId);
		return Optional.of(chargeId);
	}

	private void markCancelled(String chargeId) {
		transactions.executeWithoutResult(status -> cancels.findById(chargeId)
				.ifPresent(row -> row.setCancelledAt(Instant.now())));
	}

}
