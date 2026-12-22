package com.TaskManagement.TaskManager.Config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import org.springframework.security.converter.RsaKeyConverters;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;

import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;

@Configuration
public class RsaKeyConfig {

    // Injects the RSA public and private key resources from the application properties
    @Value("${rsa.public-key}")
    private Resource publicKeyResource;

    @Value("${rsa.private-key}")
    private Resource privateKeyResource;

    @Value("${jwt.issuer}")
    private String issuer;

    @Bean
    public RSAPublicKey rsaPublicKey() throws IOException {

        try (InputStream input =
                     publicKeyResource.getInputStream()) {

            // Converts the public key from the resource to an RSAPublicKey object
            return RsaKeyConverters.x509().convert(input);
        }
    }

    @Bean
    public RSAPrivateKey rsaPrivateKey() throws IOException {

        try (InputStream input =
                     privateKeyResource.getInputStream()) {

            // Converts the private key from the resource to an RSAPrivateKey object
            return RsaKeyConverters.pkcs8().convert(input);
        }
    }

    @Bean
    public JwtEncoder jwtEncoder(
            RSAPublicKey publicKey,
            RSAPrivateKey privateKey
    ) {

        RSAKey rsaKey = new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .build();
        // Creates a NimbusJwtEncoder using the RSA key pair for signing JWTs
        //Generates and signs JWTs
        return new NimbusJwtEncoder(
                new ImmutableJWKSet<>(new JWKSet(rsaKey))
        );
    }
 
    @Bean
    public JwtDecoder jwtDecoder(RSAPublicKey publicKey) {

        // Creates a NimbusJwtDecoder using the provided RSA public key and configures it with validators for expiration, issuer, and required claims
        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withPublicKey(publicKey)
                        .signatureAlgorithm(SignatureAlgorithm.RS256)
                        .build();//Only tokens signed using the expected algorithm and RSA key will be accepted.

        // Validate expiration without clock skew
        JwtTimestampValidator timestampValidator =
                new JwtTimestampValidator(Duration.ZERO);

        // Validate issuer
        JwtIssuerValidator issuerValidator =
                new JwtIssuerValidator(issuer);

        // Validate required claims
        OAuth2TokenValidator<Jwt> claimsValidator = jwt -> {

            if (jwt.getExpiresAt() == null) {
                return invalidToken("Expiration is required");
            }

            try {
                String subject = jwt.getSubject();

                if (subject == null ||
                        Integer.parseInt(subject) <= 0) {

                    return invalidToken("Invalid user ID");
                }

            } catch (NumberFormatException exception) {

                return invalidToken("Invalid user ID");
            }

            // If all validations pass, return a success result
            return OAuth2TokenValidatorResult.success();
        };

        // Combine all validators into a DelegatingOAuth2TokenValidator and set it on the decoder
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        timestampValidator,
                        issuerValidator,
                        claimsValidator
                )
        );

        return decoder;
    }

    private OAuth2TokenValidatorResult invalidToken(
            String description
    ) {

        // Returns a failure result with an OAuth2Error containing the provided description for invalid tokens
        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                        "invalid_token",
                        description,
                        null
                )
        );
    }
}