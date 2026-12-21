package io.github.poyeshsoftware.decimal;

import static io.github.poyeshsoftware.decimal.DecimalInspector.*;
import static io.github.poyeshsoftware.decimal.DecimalInspector.Style.*;
import static io.github.poyeshsoftware.decimal.DecimalInspector.Status.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.util.*;

class ImportTest {
    @Test void rejectBeforeRounding() {
        assertEquals("[1234, 1.234]", inspect("1,234", AUTO, 2).candidates().toString());
        assertEquals(AMBIGUOUS, inspect("0.000", AUTO, 2).status());
        assertTrue(inspect("1,234", AUTO, 2).accepted().isEmpty());
        assertEquals(SCALE, inspect("1,234", COMMA, 2).status());
        assertEquals("1234", inspect("1,234", DOT, 2).accepted().get().toPlainString());
    }
    @Test void corrupt() {
        for (var s : List.of("1.2.3","12,34,56","12 USD","1e8","--1",".25","1.","NaN","2\n3"))
            assertEquals(INVALID, inspect(s, AUTO, 2).status(),s);
        assertEquals(TOO_LONG, inspect("9".repeat(4097), AUTO, 2).status());
        assertEquals(EMPTY, inspect(null,AUTO,2).status());
        assertThrows(IllegalArgumentException.class, () -> inspect("3",DOT,-1));
    }
    @Test void manyValues() {
        for (int i=0; i<10000; i++) {
            String s = String.format(Locale.US,"%,d.20",-i);
            assertEquals(s.replace(",",""),inspect(s,AUTO,2).accepted().get().toPlainString());
            assertEquals(inspect(s,AUTO,2),inspect(String.format(Locale.GERMANY,"%,d,20",-i),AUTO,2));
        }
    }
    @Test void report() {
        List<Long> bad = new ArrayList<>();
        var totals = audit(List.of(" +4.20 ","1,234","-2.0300","","5"), AUTO, 2,
            (i,r) -> { if (r.accepted().isEmpty()) bad.add(i); });
        assertEquals(List.of(2L,3L,4L),bad);
        assertEquals(2L, totals.get(OK));
    }
}
