package io.github.yuk1h1ra.hydracopy.command;

import io.github.yuk1h1ra.hydracopy.parse.AttackTypeResolver;
import io.github.yuk1h1ra.hydracopy.parse.AttackTypeResolver.AttackType;
import io.github.yuk1h1ra.hydracopy.parse.ParsedRequest;

import java.util.ArrayList;
import java.util.List;

public final class HydraCommandBuilder {

    private HydraCommandBuilder() {}

    public static HydraCommand build(ParsedRequest request, BuildOptions opts) {
        AttackType type = AttackTypeResolver.resolve(request);
        return build(request, type, opts);
    }

    public static HydraCommand build(ParsedRequest request, AttackType type, BuildOptions opts) {
        List<String> flags = new ArrayList<>();
        if (opts.usersFile != null && !opts.usersFile.isEmpty()) {
            flags.add("-L");
            flags.add(opts.usersFile);
        }
        if (opts.passwordsFile != null && !opts.passwordsFile.isEmpty()) {
            flags.add("-P");
            flags.add(opts.passwordsFile);
        }
        if (opts.threads > 0) {
            flags.add("-t");
            flags.add(Integer.toString(opts.threads));
        }
        if (opts.stopOnFirst) {
            flags.add("-f");
        }
        if (opts.verbose) {
            flags.add("-V");
        }
        if (opts.extraArgs != null) {
            flags.addAll(opts.extraArgs);
        }

        Integer port = isDefaultPort(request) ? null : request.port();
        String service = type.serviceName(request.secure());
        String spec = buildServiceSpec(request, type, opts);

        return new HydraCommand(flags, port, request.host(), service, spec);
    }

    private static boolean isDefaultPort(ParsedRequest request) {
        if (request.port() <= 0) return true;
        if (request.secure() && request.port() == 443) return true;
        if (!request.secure() && request.port() == 80) return true;
        return false;
    }

    private static String buildServiceSpec(ParsedRequest request, AttackType type, BuildOptions opts) {
        switch (type) {
            case HTTP_GET_BASIC:
                return request.path();
            case HTTP_POST_FORM:
                return buildFormSpec(request.path(),
                        rewriteForm(request.bodyParams(), opts.userField, opts.passField),
                        opts);
            case HTTP_GET_FORM:
                return buildFormSpec(request.path(),
                        rewriteForm(request.queryParams(), opts.userField, opts.passField),
                        opts);
            case UNSUPPORTED:
            default:
                // Best-effort POST template so the user can edit it.
                List<ParsedRequest.NameValue> guessed = request.bodyParams().isEmpty()
                        ? request.queryParams()
                        : request.bodyParams();
                return buildFormSpec(request.path(),
                        rewriteForm(guessed, opts.userField, opts.passField),
                        opts);
        }
    }

    private static String buildFormSpec(String path, String body, BuildOptions opts) {
        String condPrefix = opts.useSuccessString ? "S=" : "F=";
        String condition = condPrefix + (opts.failString == null ? "" : opts.failString);
        // hydra uses ':' as the separator inside the service spec; escape literal ':' with '\:'.
        return escapeColons(path) + ":" + escapeColons(body) + ":" + escapeColons(condition);
    }

    private static String rewriteForm(List<ParsedRequest.NameValue> params, String userField, String passField) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (ParsedRequest.NameValue p : params) {
            if (!first) sb.append('&');
            first = false;
            sb.append(p.name).append('=');
            if (userField != null && p.name.equals(userField)) {
                sb.append("^USER^");
            } else if (passField != null && p.name.equals(passField)) {
                sb.append("^PASS^");
            } else {
                sb.append(p.value);
            }
        }
        return sb.toString();
    }

    private static String escapeColons(String s) {
        if (s == null) return "";
        // Escape ':' -> '\:' without double-escaping pre-escaped ones.
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length() && s.charAt(i + 1) == ':') {
                out.append("\\:");
                i++;
            } else if (c == ':') {
                out.append("\\:");
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
