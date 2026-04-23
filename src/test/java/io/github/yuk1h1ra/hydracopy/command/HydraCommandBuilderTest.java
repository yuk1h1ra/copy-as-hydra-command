package io.github.yuk1h1ra.hydracopy.command;

import io.github.yuk1h1ra.hydracopy.parse.ParsedRequest;
import io.github.yuk1h1ra.hydracopy.parse.RequestParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HydraCommandBuilderTest {

    private static String loadFixture(String name) throws IOException {
        return new String(
                Objects.requireNonNull(
                        HydraCommandBuilderTest.class.getResourceAsStream("/fixtures/" + name)).readAllBytes(),
                StandardCharsets.UTF_8);
    }

    @Test
    void buildsDvwaPostFormCommand() throws Exception {
        ParsedRequest r = RequestParser.fromRawText(
                loadFixture("dvwa-login-post.txt"), false, null, 4280);
        BuildOptions opts = BuildOptions.builder()
                .userField("username")
                .passField("password")
                .failString("Login failed")
                .usersFile("users.txt")
                .passwordsFile("rockyou.txt")
                .threads(16)
                .stopOnFirst(true)
                .verbose(true)
                .build();

        HydraCommand cmd = HydraCommandBuilder.build(r, opts);

        String formatted = HydraCommandFormatter.format(cmd);
        assertEquals(
                "hydra -L users.txt -P rockyou.txt -t 16 -f -V -s 4280 127.0.0.1 http-post-form "
                        + "'/login.php:username=^USER^&password=^PASS^&Login=Login&user_token=xx:F=Login failed'",
                formatted);
    }

    @Test
    void buildsBasicAuthCommandOmittingServiceSpecBody() throws Exception {
        ParsedRequest r = RequestParser.fromRawText(
                loadFixture("basic-auth-get.txt"), false, null, 8080);
        BuildOptions opts = BuildOptions.builder()
                .usersFile("users.txt")
                .passwordsFile("pw.txt")
                .threads(4)
                .stopOnFirst(false)
                .verbose(false)
                .build();

        HydraCommand cmd = HydraCommandBuilder.build(r, opts);
        assertEquals("http-get", cmd.service());
        assertTrue(cmd.serviceSpec().isPresent());
        assertEquals("/secret/area", cmd.serviceSpec().get());

        String formatted = HydraCommandFormatter.format(cmd);
        assertEquals("hydra -L users.txt -P pw.txt -t 4 -s 8080 victim.example http-get /secret/area",
                formatted);
    }

    @Test
    void buildsGetFormCommand() throws Exception {
        ParsedRequest r = RequestParser.fromRawText(
                loadFixture("get-login.txt"), false, null, 80);
        BuildOptions opts = BuildOptions.builder()
                .userField("username")
                .passField("password")
                .failString("wrong")
                .usersFile("u.txt")
                .passwordsFile("p.txt")
                .threads(8)
                .stopOnFirst(true)
                .verbose(false)
                .build();

        HydraCommand cmd = HydraCommandBuilder.build(r, opts);
        String formatted = HydraCommandFormatter.format(cmd);
        assertEquals(
                "hydra -L u.txt -P p.txt -t 8 -f example.com http-get-form "
                        + "'/login:username=^USER^&password=^PASS^&redirect=%2Fhome:F=wrong'",
                formatted);
    }

    @Test
    void omitsPortFlagForDefaultPorts() {
        ParsedRequest r = RequestParser.fromComponents(
                "POST", true, "secure.example", 443, "/api/login", "",
                List.of(new ParsedRequest.NameValue("Content-Type", "application/x-www-form-urlencoded")),
                "user=a&pass=b");
        BuildOptions opts = BuildOptions.builder()
                .userField("user").passField("pass")
                .failString("bad").usersFile("u").passwordsFile("p")
                .threads(1).stopOnFirst(false).verbose(false)
                .build();
        HydraCommand cmd = HydraCommandBuilder.build(r, opts);
        assertTrue(cmd.port().isEmpty());
        assertEquals("https-post-form", cmd.service());
    }

    @Test
    void supportsSuccessStringToggle() {
        ParsedRequest r = RequestParser.fromComponents(
                "POST", false, "h", 80, "/x", "",
                List.of(new ParsedRequest.NameValue("Content-Type", "application/x-www-form-urlencoded")),
                "user=a&pass=b");
        BuildOptions opts = BuildOptions.builder()
                .userField("user").passField("pass")
                .useSuccessString(true)
                .failString("Welcome")
                .usersFile("u").passwordsFile("p")
                .threads(1).stopOnFirst(false).verbose(false)
                .build();
        HydraCommand cmd = HydraCommandBuilder.build(r, opts);
        assertTrue(cmd.serviceSpec().get().endsWith(":S=Welcome"));
    }
}
