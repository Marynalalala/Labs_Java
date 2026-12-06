package ua.kpi.comsys.collections;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Аналізатор логів сервера у форматі Common Log Format.
 * Рядки, які не відповідають формату, ігноруються.
 */
public class LogAnalyzer {

    /**
     * Формат рядка: IP ident user [дата] "запит" статус розмір.
     * Приклад: 127.0.0.1 ident alice [01/May/2025:07:20:10 +0000] "GET /index.html HTTP/1.1" 200 9481
     */
    private static final Pattern LOG_PATTERN = Pattern.compile(
            "^(\\S+) \\S+ \\S+ \\[[^\\]]+\\] \"[^\"]*\" \\d{3} (?:\\d+|-)$");

    /**
     * Повертає множину унікальних IP-адрес з логів.
     *
     * @param logLines рядки логу
     * @return унікальні IP-адреси
     * @throws IllegalArgumentException якщо logLines дорівнює null
     */
    public Set<String> getUniqueIps(List<String> logLines) {
        if (logLines == null) {
            throw new IllegalArgumentException("logLines cannot be null");
        }

        Set<String> ips = new LinkedHashSet<>();
        for (String line : logLines) {
            String ip = extractIp(line);
            if (ip != null) {
                ips.add(ip);
            }
        }
        return ips;
    }

    /**
     * Повертає topN найчастіших IP-адрес за спаданням частоти.
     * При однаковій частоті адреси сортуються за алфавітом.
     *
     * @param logLines рядки логу
     * @param topN     скільки адрес повернути (більше нуля)
     * @return список найчастіших IP-адрес
     * @throws IllegalArgumentException якщо logLines дорівнює null або topN не більше нуля
     */
    public List<String> getTopIps(List<String> logLines, int topN) {
        if (logLines == null) {
            throw new IllegalArgumentException("logLines cannot be null");
        }
        if (topN <= 0) {
            throw new IllegalArgumentException("topN must be greater than 0");
        }

        Map<String, Integer> counts = new HashMap<>();
        for (String line : logLines) {
            String ip = extractIp(line);
            if (ip != null) {
                counts.merge(ip, 1, Integer::sum);
            }
        }

        List<String> ips = new ArrayList<>(counts.keySet());
        ips.sort((a, b) -> {
            int byCount = Integer.compare(counts.get(b), counts.get(a));
            return byCount != 0 ? byCount : a.compareTo(b);
        });

        return new ArrayList<>(ips.subList(0, Math.min(topN, ips.size())));
    }

    /** Повертає IP з рядка логу або null, якщо рядок не відповідає формату. */
    private String extractIp(String line) {
        if (line == null) {
            return null;
        }
        Matcher matcher = LOG_PATTERN.matcher(line);
        return matcher.matches() ? matcher.group(1) : null;
    }
}