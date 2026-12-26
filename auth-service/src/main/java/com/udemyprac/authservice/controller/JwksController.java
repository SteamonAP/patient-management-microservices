package com.udemyprac.authservice.controller;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class JwksController {
    private final RSAKey jwtRsaKey;

    @Operation(summary = "Expose the RSA public key as a JWK Set")
    @GetMapping("/jwks")
    public Map<String, Object> jwks() {
        // toPublicJWK() strips the private part; toJSONObject() yields { "keys": [ ... ] }
        return new JWKSet(jwtRsaKey.toPublicJWK()).toJSONObject();
    }
}
