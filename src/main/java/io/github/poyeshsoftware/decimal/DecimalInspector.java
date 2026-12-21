package io.github.poyeshsoftware.decimal;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

/** Validate a complete field under one or both Western grouping conventions. */
public final class DecimalInspector {
    private DecimalInspector() {}

    /** DOT means decimal point, COMMA means decimal comma. AUTO checks both. */
    public enum Style { DOT, COMMA, AUTO }

    /** SCALE means the only interpretation exceeds the caller's fractional limit. */
    public enum Status { OK, EMPTY, INVALID, AMBIGUOUS, SCALE, TOO_LONG }

    /** Immutable interpretations in decimal-point-first order. */
    public record Result(Status status, List<BigDecimal> candidates) {
        public Result { candidates = List.copyOf(candidates); }
        /** Return a value only when it can safely be accepted. */
        public Optional<BigDecimal> accepted() {
            return status == Status.OK ? Optional.of(candidates.get(0)) : Optional.empty();
        }
    }

    private static final Pattern DOT = Pattern.compile("[+-]?(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})++)(?:[.][0-9]+)?");
    private static final Pattern COMMA = Pattern.compile("[+-]?(?:[0-9]+|[0-9]{1,3}(?:[.][0-9]{3})++)(?:,[0-9]+)?");

    /**
     * Check ambiguity before enforcing scale. Never infer a style from previous rows.
     * @param raw input including optional outer whitespace, null counts as empty
     * @param style decimal separator policy
     * @param maxScale maximum digits after separator, nonnegative
     * @return diagnostics including interpretations even on scale failure
     */
    public static Result inspect(String raw, Style style, int maxScale) {
        Objects.requireNonNull(style);
        if (maxScale < 0) throw new IllegalArgumentException("negative scale");
        if (raw != null && raw.length() > 4096) return new Result(Status.TOO_LONG, List.of());
        String s = raw == null ? "" : raw.strip();
        if (s.isEmpty()) return new Result(Status.EMPTY, List.of());
        var values = new LinkedHashSet<BigDecimal>();
        if (style != Style.COMMA && DOT.matcher(s).matches())
            values.add(new BigDecimal(s.replace(",", "")));
        if (style != Style.DOT && COMMA.matcher(s).matches())
            values.add(new BigDecimal(s.replace(".", "").replace(',', '.')));
        Status status = values.isEmpty() ? Status.INVALID :
            values.size() > 1 ? Status.AMBIGUOUS :
            values.iterator().next().scale() > maxScale ? Status.SCALE : Status.OK;
        return new Result(status, List.copyOf(values));
    }

    /**
     * Visit each input once and count outcomes. Callback exceptions propagate immediately.
     * @param fields parsed fields from one column
     * @param style decimal separator policy
     * @param maxScale maximum fractional digits
     * @param visitor receives one-based record number and result
     * @return counts for statuses encountered
     */
    public static Map<Status,Long> audit(Iterable<String> fields, Style style, int maxScale,
                                        BiConsumer<Long,Result> visitor) {
        var counts = new EnumMap<Status,Long>(Status.class);
        long row = 0;
        for (String field : fields) {
            var result = inspect(field, style, maxScale);
            visitor.accept(++row, result);
            counts.merge(result.status(), 1L, Long::sum);
        }
        return Collections.unmodifiableMap(counts);
    }
}
