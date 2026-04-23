package io.github.yuk1h1ra.hydracopy.command;

public final class HydraCommandFormatter {

    private HydraCommandFormatter() {}

    public static String format(HydraCommand cmd) {
        StringBuilder sb = new StringBuilder("hydra");
        for (String flag : cmd.flags()) {
            sb.append(' ').append(shellQuote(flag));
        }
        if (cmd.port().isPresent()) {
            sb.append(" -s ").append(cmd.port().get());
        }
        sb.append(' ').append(shellQuote(cmd.host()));
        sb.append(' ').append(shellQuote(cmd.service()));
        if (cmd.serviceSpec().isPresent()) {
            sb.append(' ').append(shellQuote(cmd.serviceSpec().get()));
        }
        return sb.toString();
    }

    /**
     * Wraps the argument in single quotes, escaping embedded single quotes using the
     * standard POSIX idiom {@code '\''} (close-quote, escaped quote, reopen-quote).
     * Arguments containing only "safe" characters are returned as-is to keep the
     * command readable.
     */
    static String shellQuote(String arg) {
        if (arg == null || arg.isEmpty()) return "''";
        if (isSafe(arg)) return arg;
        StringBuilder sb = new StringBuilder(arg.length() + 2);
        sb.append('\'');
        for (int i = 0; i < arg.length(); i++) {
            char c = arg.charAt(i);
            if (c == '\'') {
                sb.append("'\\''");
            } else {
                sb.append(c);
            }
        }
        sb.append('\'');
        return sb.toString();
    }

    private static boolean isSafe(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean ok = (c >= 'A' && c <= 'Z')
                    || (c >= 'a' && c <= 'z')
                    || (c >= '0' && c <= '9')
                    || c == '_' || c == '-' || c == '.' || c == '/' || c == '=' || c == ',' || c == ':'
                    || c == '@' || c == '+';
            if (!ok) return false;
        }
        return true;
    }
}
