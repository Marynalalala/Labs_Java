package ua.kpi.comsys.collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Тести LogAnalyzer: унікальні IP, топ IP, tie-breaking, ігнорування некоректних рядків та винятки. */
class LogAnalyzerTest {

    private LogAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        analyzer = new LogAnalyzer();
    }

    /** Формує коректний рядок Common Log Format для заданого IP. */
    private static String line(String ip) {
        return ip + " ident alice [01/May/2025:07:20:10 +0000] \"GET /index.html HTTP/1.1\" 200 9481";
    }

    // getUniqueIps

    @Test
    void getUniqueIpsNullThrows() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> analyzer.getUniqueIps(null));
        assertEquals("logLines cannot be null", ex.getMessage());
    }

    @Test
    void getUniqueIpsEmptyListReturnsEmptySet() {
        assertTrue(analyzer.getUniqueIps(new ArrayList<>()).isEmpty());
    }

    @Test
    void getUniqueIpsRemovesDuplicates() {
        List<String> lines = Arrays.asList(
                line("10.0.0.1"), line("10.0.0.2"), line("10.0.0.1"));
        assertEquals(Set.of("10.0.0.1", "10.0.0.2"), analyzer.getUniqueIps(lines));
    }

    @Test
    void getUniqueIpsIgnoresInvalidLines() {
        List<String> lines = Arrays.asList(
                line("10.0.0.1"),
                "this is not a log line",
                "",
                null,
                "10.0.0.9 - - [01/May/2025:07:20:10 +0000] \"GET / HTTP/1.1\" abc 100");
        assertEquals(Set.of("10.0.0.1"), analyzer.getUniqueIps(lines));
    }

    @Test
    void getUniqueIpsAcceptsDashAsSize() {
        List<String> lines = List.of(
                "10.0.0.5 - - [01/May/2025:07:20:10 +0000] \"GET / HTTP/1.1\" 304 -");
        assertEquals(Set.of("10.0.0.5"), analyzer.getUniqueIps(lines));
    }

    // getTopIps: винятки

    @Test
    void getTopIpsNullThrows() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> analyzer.getTopIps(null, 3));
        assertEquals("logLines cannot be null", ex.getMessage());
    }

    @Test
    void getTopIpsZeroTopNThrows() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> analyzer.getTopIps(List.of(line("10.0.0.1")), 0));
        assertEquals("topN must be greater than 0", ex.getMessage());
    }

    @Test
    void getTopIpsNegativeTopNThrows() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> analyzer.getTopIps(List.of(line("10.0.0.1")), -1));
        assertEquals("topN must be greater than 0", ex.getMessage());
    }

    // getTopIps: логіка

    @Test
    void getTopIpsEmptyListReturnsEmptyList() {
        assertTrue(analyzer.getTopIps(new ArrayList<>(), 3).isEmpty());
    }

    @Test
    void getTopIpsSortsByFrequencyDescending() {
        List<String> lines = Arrays.asList(
                line("10.0.0.1"),
                line("10.0.0.2"), line("10.0.0.2"), line("10.0.0.2"),
                line("10.0.0.3"), line("10.0.0.3"));
        assertEquals(List.of("10.0.0.2", "10.0.0.3", "10.0.0.1"),
                analyzer.getTopIps(lines, 3));
    }

    @Test
    void getTopIpsTieBrokenAlphabetically() {
        List<String> lines = Arrays.asList(
                line("10.0.0.2"), line("10.0.0.2"),
                line("10.0.0.1"), line("10.0.0.1"),
                line("10.0.0.3"), line("10.0.0.3"), line("10.0.0.3"));
        assertEquals(List.of("10.0.0.3", "10.0.0.1", "10.0.0.2"),
                analyzer.getTopIps(lines, 3));
    }

    @Test
    void getTopIpsLimitsResultToTopN() {
        List<String> lines = Arrays.asList(
                line("10.0.0.1"),
                line("10.0.0.2"), line("10.0.0.2"),
                line("10.0.0.3"), line("10.0.0.3"), line("10.0.0.3"));
        assertEquals(List.of("10.0.0.3", "10.0.0.2"), analyzer.getTopIps(lines, 2));
    }

    @Test
    void getTopIpsReturnsAllWhenFewerUniqueThanTopN() {
        List<String> lines = Arrays.asList(
                line("10.0.0.2"), line("10.0.0.1"), line("10.0.0.1"));
        assertEquals(List.of("10.0.0.1", "10.0.0.2"), analyzer.getTopIps(lines, 10));
    }

    @Test
    void getTopIpsIgnoresInvalidLines() {
        List<String> lines = Arrays.asList(
                line("10.0.0.1"), "garbage", null, line("10.0.0.1"), line("10.0.0.2"));
        assertEquals(List.of("10.0.0.1", "10.0.0.2"), analyzer.getTopIps(lines, 5));
    }
}