package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class JsonLogTest {

    @Test
    void escapesWhatWouldBreakJson() {
        assertEquals("say \\\"hi\\\"", JsonLog.escape("say \"hi\""));
        assertEquals("back\\\\slash", JsonLog.escape("back\\slash"));
        assertEquals("line\\nbreak\\ttab", JsonLog.escape("line\nbreak\ttab"));
        assertEquals("bell\\u0007", JsonLog.escape("bell\u0007"));
        assertEquals("héllo", JsonLog.escape("héllo"));
    }

    @Test
    void producesOneJsonObjectWithTheExpectedFields() {
        String line = new JsonLog("svc").line("INFO", "Greeted \"you\"");

        assertTrue(line.startsWith("{\"@timestamp\":\""));
        assertTrue(line.contains("\"level\":\"INFO\""));
        assertTrue(line.contains("\"service\":\"svc\""));
        assertTrue(line.contains("\"message\":\"Greeted \\\"you\\\"\""));
        assertFalse(line.contains("trace_id"), "no span is active in this test, so no trace id");
        assertTrue(line.endsWith("}"));
    }
}
