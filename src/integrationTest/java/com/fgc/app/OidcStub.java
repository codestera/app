package com.fgc.app;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;

/** Local OpenID provider so the OAuth client performs a real code exchange. */
final class OidcStub {

	private final HttpsServer server;
	private final KeyPair keys;
	private final Map<String, String> nonceByCode = new ConcurrentHashMap<>();

	private OidcStub() throws Exception {
		keys = KeyPairGenerator.getInstance("RSA").generateKeyPair();
		server = HttpsServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.setHttpsConfigurator(new HttpsConfigurator(ssl()));
		server.createContext("/", this::route);
		server.start();
	}

	static OidcStub start() {
		try {
			trustLocalIssuer();
			return new OidcStub();
		}
		catch (Exception exception) {
			throw new IllegalStateException(exception);
		}
	}

	String issuer() {
		return "https://127.0.0.1:" + server.getAddress().getPort();
	}

	private static void trustLocalIssuer() throws Exception {
		Path trustStore = Files.createTempFile("corner-shelf-oidc-", ".p12");
		try (InputStream input = OidcStub.class.getResourceAsStream("/oidc-trust.p12")) {
			if (input == null) {
				throw new IllegalStateException("oidc-trust.p12 is missing");
			}
			Files.copy(input, trustStore, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		}
		System.setProperty("javax.net.ssl.trustStore", trustStore.toString());
		System.setProperty("javax.net.ssl.trustStorePassword", "changeit");
		System.setProperty("javax.net.ssl.trustStoreType", "PKCS12");
	}

	private static SSLContext ssl() throws Exception {
		KeyStore keys = KeyStore.getInstance("PKCS12");
		try (InputStream input = OidcStub.class.getResourceAsStream("/oidc.p12")) {
			keys.load(input, "changeit".toCharArray());
		}
		KeyManagerFactory managers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
		managers.init(keys, "changeit".toCharArray());
		SSLContext context = SSLContext.getInstance("TLS");
		context.init(managers.getKeyManagers(), null, null);
		return context;
	}

	private void route(HttpExchange exchange) throws IOException {
		try {
			String path = exchange.getRequestURI().getPath();
			if (path.equals("/.well-known/openid-configuration")) {
				json(exchange, discovery());
			}
			else if (path.equals("/jwks") || path.equals("/oauth2/v1/keys")) {
				json(exchange, jwks());
			}
			else if (path.equals("/authorize") || path.equals("/oauth2/v1/authorize")) {
				Map<String, String> query = parse(exchange.getRequestURI().getRawQuery());
				String code = "code-" + nonceByCode.size();
				nonceByCode.put(code, query.getOrDefault("nonce", ""));
				String location = query.get("redirect_uri") + "?code=" + code + "&state=" + query.get("state");
				exchange.getResponseHeaders().add("Location", location);
				exchange.sendResponseHeaders(302, -1);
			}
			else if (path.equals("/token") || path.equals("/oauth2/v1/token")) {
				String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
				Map<String, String> form = parse(body);
				json(exchange, "{\"access_token\":\"access\",\"token_type\":\"Bearer\",\"expires_in\":3600,\"id_token\":\""
						+ idToken(form.get("code")) + "\"}");
			}
			else if (path.equals("/userinfo") || path.equals("/oauth2/v1/userinfo")) {
				json(exchange, "{\"sub\":\"ada\",\"email\":\"ada@example.com\"}");
			}
			else {
				exchange.sendResponseHeaders(404, -1);
			}
		}
		catch (Exception exception) {
			exchange.sendResponseHeaders(500, -1);
		}
		finally {
			exchange.close();
		}
	}

	private String discovery() {
		String issuer = issuer();
		return "{\"issuer\":\"" + issuer + "\",\"authorization_endpoint\":\"" + issuer + "/authorize\",\"token_endpoint\":\""
				+ issuer + "/token\",\"jwks_uri\":\"" + issuer + "/jwks\",\"userinfo_endpoint\":\"" + issuer
				+ "/userinfo\",\"response_types_supported\":[\"code\"],\"subject_types_supported\":[\"public\"],"
				+ "\"id_token_signing_alg_values_supported\":[\"RS256\"]}";
	}

	private String jwks() {
		RSAPublicKey publicKey = (RSAPublicKey) keys.getPublic();
		return "{\"keys\":[{\"kty\":\"RSA\",\"kid\":\"corner\",\"use\":\"sig\",\"alg\":\"RS256\",\"n\":\""
				+ unsigned(publicKey.getModulus()) + "\",\"e\":\"" + unsigned(publicKey.getPublicExponent()) + "\"}]}";
	}

	private String idToken(String code) throws Exception {
		long now = Instant.now().getEpochSecond();
		String nonce = nonceByCode.getOrDefault(code, "");
		String payload = "{\"iss\":\"" + issuer() + "\",\"sub\":\"ada\",\"aud\":\"corner-shelf\",\"azp\":\"corner-shelf\","
				+ "\"exp\":" + (now + 3600) + ",\"iat\":" + now + ",\"nonce\":\"" + nonce
				+ "\",\"email\":\"ada@example.com\",\"email_verified\":true}";
		String header = b64("{\"alg\":\"RS256\",\"kid\":\"corner\",\"typ\":\"JWT\"}");
		String body = b64(payload);
		Signature signature = Signature.getInstance("SHA256withRSA");
		signature.initSign(keys.getPrivate());
		signature.update((header + "." + body).getBytes(StandardCharsets.US_ASCII));
		return header + "." + body + "." + b64(signature.sign());
	}

	private static void json(HttpExchange exchange, String body) throws IOException {
		byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().add("Content-Type", "application/json");
		exchange.sendResponseHeaders(200, bytes.length);
		try (OutputStream output = exchange.getResponseBody()) {
			output.write(bytes);
		}
	}

	private static Map<String, String> parse(String raw) {
		Map<String, String> values = new HashMap<>();
		if (raw == null || raw.isBlank()) {
			return values;
		}
		for (String pair : raw.split("&")) {
			int eq = pair.indexOf('=');
			if (eq < 0) {
				continue;
			}
			values.put(decode(pair.substring(0, eq)), decode(pair.substring(eq + 1)));
		}
		return values;
	}

	private static String decode(String value) {
		return URLDecoder.decode(value, StandardCharsets.UTF_8);
	}

	private static String b64(String value) {
		return b64(value.getBytes(StandardCharsets.UTF_8));
	}

	private static String b64(byte[] value) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
	}

	private static String unsigned(BigInteger value) {
		byte[] bytes = value.toByteArray();
		if (bytes.length > 1 && bytes[0] == 0) {
			bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
		}
		return b64(bytes);
	}

}
