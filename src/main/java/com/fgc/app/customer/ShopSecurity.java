package com.fgc.app.customer;

import java.util.Locale;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
public class ShopSecurity {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, CustomerDirectory customers) throws Exception {
		CsrfTokenRequestAttributeHandler csrfTokens = new CsrfTokenRequestAttributeHandler();
		csrfTokens.setCsrfRequestAttributeName(null);
		return http
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/oauth2/**", "/login/**", "/error").permitAll()
						.requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/prometheus").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/payments/webhook").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/products/**", "/api/books/**", "/api/gadgets/**",
								"/api/gift-cards/**", "/api/browse", "/api/shelves", "/api/categories", "/api/tags",
								"/api/shop", "/api/search", "/api/deals/**")
						.permitAll()
						.anyRequest().authenticated())
				.oauth2Login(login -> login.userInfoEndpoint(info -> info.oidcUserService(rememberShopper(customers))))
				.exceptionHandling(errors -> errors
						.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
				.csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
						.csrfTokenRequestHandler(csrfTokens))
				.build();
	}

	private static OAuth2UserService<OidcUserRequest, OidcUser> rememberShopper(CustomerDirectory customers) {
		OidcUserService delegate = new OidcUserService();
		return request -> {
			OidcUser user = delegate.loadUser(request);
			String email = user.getEmail();
			if (email == null || email.isBlank()) {
				throw new IllegalArgumentException("The signed-in account has no email");
			}
			customers.remember(email.toLowerCase(Locale.ROOT));
			return user;
		};
	}

}
