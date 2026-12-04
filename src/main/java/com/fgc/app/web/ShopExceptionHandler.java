package com.fgc.app.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.fgc.app.common.ActionRequiredException;
import com.fgc.app.common.IdempotencyException;
import com.fgc.app.common.NotFoundException;
import com.fgc.app.common.OutOfStockException;
import com.fgc.app.common.PaymentDeclinedException;
import com.fgc.app.common.ShopException;
import com.fgc.app.common.TooManyAttemptsException;

/** RFC 7807 bodies, which is what Spring uses for HTTP errors. */
@RestControllerAdvice
public class ShopExceptionHandler {

	@ExceptionHandler(NotFoundException.class)
	ProblemDetail notFound(NotFoundException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
	}

	@ExceptionHandler(OutOfStockException.class)
	ProblemDetail outOfStock(OutOfStockException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
	}

	@ExceptionHandler(IdempotencyException.class)
	ProblemDetail idempotency(IdempotencyException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
	}

	@ExceptionHandler(ActionRequiredException.class)
	ProblemDetail actionRequired(ActionRequiredException exception) {
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.ACCEPTED, exception.getMessage());
		detail.setProperty("chargeId", exception.chargeId());
		return detail;
	}

	@ExceptionHandler(PaymentDeclinedException.class)
	ProblemDetail declined(PaymentDeclinedException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.PAYMENT_REQUIRED, exception.getMessage());
	}

	@ExceptionHandler(TooManyAttemptsException.class)
	ProblemDetail tooManyAttempts(TooManyAttemptsException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, exception.getMessage());
	}

	@ExceptionHandler({ IllegalArgumentException.class, ShopException.class })
	ProblemDetail badRequest(RuntimeException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
	}

}
