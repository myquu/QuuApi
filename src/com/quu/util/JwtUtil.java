package com.quu.util;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Map;
import java.util.Set;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.json.JSONObject;

/**
 * Creates and validates long-lived JWT access tokens containing caller-supplied claims. 
 * Tokens are signed with HS256, while this class owns the reserved {@code iat} and {@code exp} claims so callers cannot override token lifetime.
 * 
 * The flow has 2 stages:
 * 1. Token generation. The server-side code calls {@link #generate(String, Map)} with a secret and application claims to produce a signed JWT.
 * This must be done by us and then the token be issued to the client. The client then includes the token in an HTTP Authorization header for subsequent requests.
 * The secret RT_AFFIDAVIT_SUMMARY_JWT_SECRET is stored in the server's environment and never exposed to clients. It must be at least 32 bytes long to provide sufficient key material for HMAC-SHA-256.
 * 
 * 2. Token validation. The server-side code calls {@link #getVerifiedClaims(String)} with the same secret and the Authorization header from the client request. 
 * If the token is valid, the method returns a JSON object containing the verified claims; otherwise, it returns null.
 */
public final class JwtUtil
{
	private static final String HMAC_ALGORITHM = "HmacSHA256";
	private static final String JWT_ALGORITHM = "HS256";
	private static final String TOKEN_TYPE = "JWT";
	private static final int MINIMUM_SECRET_BYTES = 32;
	private static final long TOKEN_LIFETIME_DAYS = 3650;
	private static final Set<String> RESERVED_CLAIMS = Set.of("iat", "exp");

	/**
	 * Prevents this stateless utility class from being instantiated.
	 */
	private JwtUtil()
	{
	}

	/**
	 * Creates an HS256 JWT with a ten-year lifetime and the supplied claims.
	 * This method should only be called by trusted administration code because
	 * it requires access to the server's signing secret.
	 *
	 * @param secret the server-only JWT signing secret
	 * @param customClaims the application-specific claims to include in the token (ex. "groupCode" => "MM").
	 * @return the signed JWT
	 * @throws IllegalArgumentException if the secret or custom claims are invalid
	 */
	public static String generate(String secret, Map<String, ?> customClaims)
	{
		validateSecret(secret);
		JSONObject claims = createClaims(customClaims);
		Instant now = Instant.now();
		claims.put("iat", now.getEpochSecond());
		claims.put("exp", now.plus(TOKEN_LIFETIME_DAYS, ChronoUnit.DAYS).getEpochSecond());

		JSONObject header = new JSONObject().put("alg", JWT_ALGORITHM).put("typ", TOKEN_TYPE);
		String encodedHeader = encode(header.toString().getBytes(StandardCharsets.UTF_8));
		String encodedClaims = encode(claims.toString().getBytes(StandardCharsets.UTF_8));
		String signingInput = encodedHeader + "." + encodedClaims;
		return signingInput + "." + encode(sign(signingInput, secret));
	}

	/**
	 * Validates a bearer token's format, HS256 signature, and expiration before
	 * returning its claims. Unverified claims are never returned.
	 * It confirms:
	 * The header starts with Bearer.
	 * The token has three JWT segments.
	 * The algorithm is HS256.
	 * The signature matches.
	 * The token has not expired.
	 * @param secret the server-only JWT signing secret
	 * @param authorizationHeader the complete HTTP Authorization header
	 * @return the verified claims, or {@code null} when the token is invalid
	 */
	public static JSONObject getVerifiedClaims(String secret, String authorizationHeader)
	{
		if (!isValidSecret(secret) || authorizationHeader == null
				|| !authorizationHeader.regionMatches(true, 0, "Bearer ", 0, 7))
		{
			return null;
		}

		try
		{
			String token = authorizationHeader.substring(7).trim();
			String[] parts = token.split("\\.", -1);
			if (parts.length != 3 || parts[0].isEmpty() || parts[1].isEmpty() || parts[2].isEmpty())
			{
				return null;
			}

			JSONObject header = decodeJson(parts[0]);
			if (!JWT_ALGORITHM.equals(header.optString("alg")) || !TOKEN_TYPE.equals(header.optString("typ")))
			{
				return null;
			}

			byte[] suppliedSignature = Base64.getUrlDecoder().decode(parts[2]);
			byte[] expectedSignature = sign(parts[0] + "." + parts[1], secret);
			if (!MessageDigest.isEqual(expectedSignature, suppliedSignature))
			{
				return null;
			}

			JSONObject claims = decodeJson(parts[1]);
			long expiresAt = claims.getLong("exp");
			return Instant.now().getEpochSecond() < expiresAt ? claims : null;  //If the claims has not expired, return the claims
		}
		catch (RuntimeException ex)
		{
			return null;
		}
	}

	/**
	 * Checks that the signing secret contains at least 32 UTF-8 bytes, providing
	 * sufficient key material for HMAC-SHA-256.
	 *
	 * @param secret the signing secret to inspect
	 * @return {@code true} when the secret meets the minimum length requirement
	 */
	public static boolean isValidSecret(String secret)
	{
		return secret != null && secret.getBytes(StandardCharsets.UTF_8).length >= MINIMUM_SECRET_BYTES;
	}

	/**
	 * Copies application claims into a JSON object after rejecting missing names,
	 * null values, and reserved lifetime claims.
	 *
	 * @param customClaims the application-specific claims supplied by the caller
	 * @return a JSON object containing the validated claims
	 * @throws IllegalArgumentException if any claim is invalid
	 */
	private static JSONObject createClaims(Map<String, ?> customClaims)
	{
		if (customClaims == null)
		{
			throw new IllegalArgumentException("customClaims is required");
		}

		JSONObject claims = new JSONObject();
		for (Map.Entry<String, ?> claim : customClaims.entrySet())
		{
			String name = claim.getKey();
			if (name == null || name.isBlank())
			{
				throw new IllegalArgumentException("Claim names cannot be blank");
			}
			if (RESERVED_CLAIMS.contains(name))
			{
				throw new IllegalArgumentException(name + " is managed by JwtUtil");
			}
			if (claim.getValue() == null)
			{
				throw new IllegalArgumentException("Claim values cannot be null");
			}
			claims.put(name, claim.getValue());
		}
		return claims;
	}

	/**
	 * Produces the HMAC-SHA-256 signature for a JWT header-and-payload string.
	 *
	 * @param signingInput the Base64URL-encoded header and payload joined by a period
	 * @param secret the server-only signing secret
	 * @return the raw signature bytes
	 * @throws IllegalStateException if HMAC-SHA-256 is unavailable in the runtime
	 */
	private static byte[] sign(String signingInput, String secret)
	{
		try
		{
			Mac mac = Mac.getInstance(HMAC_ALGORITHM);
			mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
			return mac.doFinal(signingInput.getBytes(StandardCharsets.US_ASCII));
		}
		catch (GeneralSecurityException ex)
		{
			throw new IllegalStateException("HMAC-SHA-256 is unavailable", ex);
		}
	}

	/**
	 * Base64URL-decodes a JWT segment and parses its UTF-8 content as JSON.
	 *
	 * @param encodedJson the encoded JWT header or claims segment
	 * @return the parsed JSON object
	 */
	private static JSONObject decodeJson(String encodedJson)
	{
		byte[] decoded = Base64.getUrlDecoder().decode(encodedJson);
		return new JSONObject(new String(decoded, StandardCharsets.UTF_8));
	}

	/**
	 * Encodes bytes using unpadded Base64URL encoding as required by JWT.
	 *
	 * @param value the bytes to encode
	 * @return the unpadded Base64URL value
	 */
	private static String encode(byte[] value)
	{
		return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
	}

	/**
	 * Enforces the minimum signing-secret length when generating a token.
	 *
	 * @param secret the signing secret to validate
	 * @throws IllegalArgumentException if the secret is missing or too short
	 */
	private static void validateSecret(String secret)
	{
		if (!isValidSecret(secret))
		{
			throw new IllegalArgumentException("The JWT signing secret must contain at least 32 bytes");
		}
	}
	
	
	/*
	public static void main(String[] args) 
	{
		
		//Run the below block to generate a 32 byte secret.
		byte[] apiKeySecretBytes = new byte[32]; // 32 bytes = 256 bits
        new SecureRandom().nextBytes(apiKeySecretBytes);
        String secureSecretString = Base64.getEncoder().encodeToString(apiKeySecretBytes);
		
		
		System.out.println(generate("u2R8fKpX9N2M4v7B5zWx1Q8sJ3m9K0t4V6x9P1z2C4b=", Map.of("groupCode", "CU")));
		
	}
	*/
}
