package io.github.yuk1h1ra.hydracopy.parse;

import io.github.yuk1h1ra.hydracopy.parse.AttackTypeResolver.AttackType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AttackTypeResolverTest {

    @Test
    void basicAuthTakesPrecedence() {
        ParsedRequest r = RequestParser.fromComponents(
                "POST", false, "h", 80, "/x", "",
                List.of(
                        new ParsedRequest.NameValue("Authorization", "Basic YWRtaW46YWRtaW4="),
                        new ParsedRequest.NameValue("Content-Type", "application/x-www-form-urlencoded")),
                "username=a&password=b");
        assertEquals(AttackType.HTTP_GET_BASIC, AttackTypeResolver.resolve(r));
    }

    @Test
    void postFormDetected() {
        ParsedRequest r = RequestParser.fromComponents(
                "POST", false, "h", 80, "/login", "",
                List.of(new ParsedRequest.NameValue("Content-Type", "application/x-www-form-urlencoded")),
                "username=a&password=b");
        assertEquals(AttackType.HTTP_POST_FORM, AttackTypeResolver.resolve(r));
    }

    @Test
    void getFormDetected() {
        ParsedRequest r = RequestParser.fromComponents(
                "GET", false, "h", 80, "/login", "user=a&pass=b",
                List.of(),
                "");
        assertEquals(AttackType.HTTP_GET_FORM, AttackTypeResolver.resolve(r));
    }

    @Test
    void unsupportedWhenNoCredentialParams() {
        ParsedRequest r = RequestParser.fromComponents(
                "GET", false, "h", 80, "/", "q=1",
                List.of(),
                "");
        assertEquals(AttackType.UNSUPPORTED, AttackTypeResolver.resolve(r));
    }

    @Test
    void serviceNameReflectsTls() {
        assertEquals("https-post-form", AttackType.HTTP_POST_FORM.serviceName(true));
        assertEquals("http-get", AttackType.HTTP_GET_BASIC.serviceName(false));
        assertEquals("https-get-form", AttackType.HTTP_GET_FORM.serviceName(true));
    }
}
