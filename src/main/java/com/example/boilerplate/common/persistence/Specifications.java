package com.example.boilerplate.common.persistence;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** Small fluent builder for optional filter criteria. */
public final class Specifications<T> {

    private static final char ESCAPE = '\\';

    private final List<Specification<T>> parts = new ArrayList<>();

    private Specifications() {
    }

    public static <T> Specifications<T> builder() {
        return new Specifications<>();
    }

    public Specifications<T> eq(String attribute, Object value) {
        if (value != null) {
            parts.add((root, query, cb) -> cb.equal(root.get(attribute), value));
        }
        return this;
    }

    public <C extends Comparable<? super C>> Specifications<T> gte(String attribute, C value) {
        if (value != null) {
            parts.add((root, query, cb) -> cb.greaterThanOrEqualTo(root.<C>get(attribute), value));
        }
        return this;
    }

    public <C extends Comparable<? super C>> Specifications<T> lte(String attribute, C value) {
        if (value != null) {
            parts.add((root, query, cb) -> cb.lessThanOrEqualTo(root.<C>get(attribute), value));
        }
        return this;
    }

    /** Case-insensitive "contains" match across any of the given attributes. */
    public Specifications<T> search(String term, String... attributes) {
        if (term != null && !term.isBlank()) {
            String pattern = "%" + escapeLike(term.trim().toLowerCase(Locale.ROOT)) + "%";
            parts.add((root, query, cb) -> cb.or(Arrays.stream(attributes)
                    .map(attribute -> cb.like(cb.lower(root.<String>get(attribute)), pattern, ESCAPE))
                    .toArray(Predicate[]::new)));
        }
        return this;
    }

    public Specifications<T> and(Specification<T> specification) {
        parts.add(specification);
        return this;
    }

    public Specification<T> build() {
        return Specification.allOf(parts);
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
