package com.moaft.global.security.oauth;

import com.moaft.global.security.jwt.JwtProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

@Component
@RequiredArgsConstructor
public class OAuthCookieCodec {

    private static final String ALGORITHM = "HmacSHA256";
    private final JwtProperties jwtProperties;

    // 요청 정보 -> "본문.서명" 문자열
    public String encode(OAuth2AuthorizationRequest request) {
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
             ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(request);
            out.flush();
            String body = base64(bytes.toByteArray());
            return body + "." + base64(sign(body));
        } catch (IOException e) {
            throw new IllegalStateException("OAuth 요청 실패", e);
        }
    }

    // "본문.서명" -> 요청 정보
    // 서명이 틀리거나 형식이 다르면 null
    public OAuth2AuthorizationRequest decode(String value) {
        int dot = value.lastIndexOf(".");
        if (dot < 0) {
            return null;
        }
        String body = value.substring(0, dot);
        byte[] signature;
        try {
            signature = Base64.getUrlDecoder().decode(value.substring(dot  + 1));
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (!MessageDigest.isEqual(sign(body), signature)) {
            return null; // 위조된 쿠키
        }
        try (ObjectInputStream in = new ObjectInputStream(
                new ByteArrayInputStream(Base64.getUrlDecoder().decode(body)))) {
            return (OAuth2AuthorizationRequest) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            return null;
        }
    }
    private byte[] sign(String body) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(Base64.getDecoder().decode(jwtProperties.secret()), ALGORITHM));
            return mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("OAuth 서명 실패", e);
        }
    }
    private String base64(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
