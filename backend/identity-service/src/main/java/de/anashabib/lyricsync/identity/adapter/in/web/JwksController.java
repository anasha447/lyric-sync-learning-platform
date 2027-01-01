package de.anashabib.lyricsync.identity.adapter.in.web;

import com.nimbusds.jose.jwk.JWKSet;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** The public halves of our signing keys. With them the backend can check a token without asking us. */
@RestController
class JwksController {

    private final Map<String, Object> publicKeys;

    JwksController(JWKSet keys) {
        this.publicKeys = keys.toPublicJWKSet().toJSONObject();
    }

    @GetMapping("/.well-known/jwks.json")
    Map<String, Object> keys() {
        return publicKeys;
    }
}
