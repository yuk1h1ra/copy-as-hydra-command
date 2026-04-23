package io.github.yuk1h1ra.hydracopy.parse;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class FieldHeuristics {

    private FieldHeuristics() {}

    static final List<String> USER_CANDIDATES = Arrays.asList(
            "username", "user", "uname", "userid", "user_id",
            "login", "loginname", "email", "mail", "account");

    static final List<String> PASS_CANDIDATES = Arrays.asList(
            "password", "passwd", "pass", "pwd", "passphrase");

    public static String guessUserField(List<ParsedRequest.NameValue> params) {
        return bestMatch(params, USER_CANDIDATES);
    }

    public static String guessPasswordField(List<ParsedRequest.NameValue> params) {
        return bestMatch(params, PASS_CANDIDATES);
    }

    private static String bestMatch(List<ParsedRequest.NameValue> params, List<String> candidates) {
        if (params == null || params.isEmpty()) return null;
        // Exact (case-insensitive) match first
        for (String candidate : candidates) {
            for (ParsedRequest.NameValue p : params) {
                if (p.name.equalsIgnoreCase(candidate)) {
                    return p.name;
                }
            }
        }
        // Substring match as fallback
        for (String candidate : candidates) {
            String lc = candidate.toLowerCase(Locale.ROOT);
            for (ParsedRequest.NameValue p : params) {
                if (p.name.toLowerCase(Locale.ROOT).contains(lc)) {
                    return p.name;
                }
            }
        }
        return null;
    }
}
