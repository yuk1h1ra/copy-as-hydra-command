package io.github.yuk1h1ra.hydracopy.parse;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

class RequestParserTest {

    private static String loadFixture(String name) throws IOException {
        return new String(
                Objects.requireNonNull(
                        RequestParserTest.class.getResourceAsStream("/fixtures/" + name),
                        "fixture not found: " + name).readAllBytes(),
                StandardCharsets.UTF_8);
    }

    @Test
    void parsesDvwaPostLogin() throws Exception {
        ParsedRequest r = RequestParser.fromRawText(
                loadFixture("dvwa-login-post.txt"), false, null, 4280);
        assertEquals("POST", r.method());
        assertEquals("127.0.0.1", r.host());
        assertEquals("/login.php", r.path());
        assertTrue(r.isFormUrlEncoded());
        assertEquals(4, r.bodyParams().size());
        assertEquals("username", r.bodyParams().get(0).name);
        assertEquals("admin", r.bodyParams().get(0).value);
        assertFalse(r.basicAuth().isPresent());
    }

    @Test
    void parsesBasicAuth() throws Exception {
        ParsedRequest r = RequestParser.fromRawText(
                loadFixture("basic-auth-get.txt"), false, null, 8080);
        assertEquals("GET", r.method());
        assertEquals("victim.example", r.host());
        assertEquals("/secret/area", r.path());
        assertTrue(r.basicAuth().isPresent());
        assertEquals("admin", r.basicAuth().get().username);
        assertEquals("admin", r.basicAuth().get().password);
    }

    @Test
    void parsesGetWithQuery() throws Exception {
        ParsedRequest r = RequestParser.fromRawText(
                loadFixture("get-login.txt"), false, null, 80);
        assertEquals("GET", r.method());
        assertEquals("/login", r.path());
        assertEquals(3, r.queryParams().size());
        assertEquals("redirect", r.queryParams().get(2).name);
        assertEquals("%2Fhome", r.queryParams().get(2).value);
    }

    @Test
    void fieldHeuristicsFindsUsernameAndPassword() {
        ParsedRequest r = RequestParser.fromComponents(
                "POST", false, "h", 80, "/login", "",
                java.util.List.of(new ParsedRequest.NameValue("Content-Type", "application/x-www-form-urlencoded")),
                "email=foo&pwd=bar&csrf=x");
        assertEquals("email", FieldHeuristics.guessUserField(r.bodyParams()));
        assertEquals("pwd", FieldHeuristics.guessPasswordField(r.bodyParams()));
    }
}
