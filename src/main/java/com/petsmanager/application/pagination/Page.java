package com.petsmanager.application.pagination;

import java.util.ArrayList;
import java.util.List;

/**
 * Generic wrapper for a cursor-paginated list of items.
 *
 * <p>{@code isLast} signals whether this is the final page. When {@code false},
 * clients should pass the {@code id} of the last item in {@code content} as the
 * {@code starting_after} cursor on the next request to advance the page.</p>
 */
public class Page<T> {

    private final Boolean isLast;
    private final List<T> content;

    private Page(Builder<T> builder) {
        this.isLast = builder.isLast;
        this.content = builder.content;
    }

    public static <T> Builder<T> builder() {
        return new Builder<>();
    }

    public Boolean getIsLast() {
        return isLast;
    }

    public List<T> getContent() {
        return content;
    }
    
    public static final class Builder<T> {

        private Boolean isLast = Boolean.TRUE;
        private List<T> content = new ArrayList<>();

        private Builder() {
        }

        public Builder<T> isLast(Boolean isLast) {
            this.isLast = isLast;
            return this;
        }

        public Builder<T> content(List<T> content) {
            this.content = content;
            return this;
        }

        public Page<T> build() {
            return new Page<>(this);
        }
    }
}
