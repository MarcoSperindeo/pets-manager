package com.petsmanager.application.pagination;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collector;

/**
 * A stream {@link Collector} that produces a {@link Page} of a given target size.
 *
 * <p>The caller must supply {@code targetSize + 1} elements to the stream so that this
 * collector can determine whether a next page exists: if the accumulated list exceeds
 * {@code targetSize}, {@code hasMore} is set to {@code true} and the extra element is
 * dropped from the returned data.</p>
 *
 * @param <T> type of items being collected
 */
public class PageCollector<T> implements Collector<T, List<T>, Page<T>> {

    private final int targetSize;

    public PageCollector(int targetSize) {
        if (targetSize <= 0) {
            throw new IllegalArgumentException("targetSize must be a positive number");
        }
        this.targetSize = targetSize;
    }

    @Override
    public Supplier<List<T>> supplier() {
        return () -> new ArrayList<>(targetSize + 1);
    }

    @Override
    public BiConsumer<List<T>, T> accumulator() {
        return List::add;
    }

    @Override
    public BinaryOperator<List<T>> combiner() {
        return (a, b) -> {
            a.addAll(b);
            return a;
        };
    }

    @Override
    public Function<List<T>, Page<T>> finisher() {
        return list -> Page.<T>builder()
                .content(list.subList(0, Math.min(list.size(), targetSize)))
                .isLast(list.size() <= targetSize)
                .build();
    }

    @Override
    public Set<Characteristics> characteristics() {
        return Collections.emptySet();
    }
}
