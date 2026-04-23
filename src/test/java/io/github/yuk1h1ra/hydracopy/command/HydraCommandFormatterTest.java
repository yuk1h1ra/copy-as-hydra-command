package io.github.yuk1h1ra.hydracopy.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HydraCommandFormatterTest {

    @Test
    void safeArgsAreUnquoted() {
        assertEquals("users.txt", HydraCommandFormatter.shellQuote("users.txt"));
        assertEquals("/etc/hosts", HydraCommandFormatter.shellQuote("/etc/hosts"));
    }

    @Test
    void spaceyArgIsSingleQuoted() {
        assertEquals("'has space'", HydraCommandFormatter.shellQuote("has space"));
    }

    @Test
    void embeddedSingleQuoteIsEscaped() {
        assertEquals("'it'\\''s'", HydraCommandFormatter.shellQuote("it's"));
    }

    @Test
    void emptyStringRendersAsEmptyQuoted() {
        assertEquals("''", HydraCommandFormatter.shellQuote(""));
    }
}
