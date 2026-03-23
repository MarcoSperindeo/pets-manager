package com.petsmanager.application.pagination;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;

class PageCollectorTest {

    private Page<Integer> collect(List<Integer> items, int targetSize) {
        return items.stream().collect(new PageCollector<>(targetSize));
    }

    @Nested
    @DisplayName("constructor")
    class Constructor {

        @Test
        @DisplayName("throws IllegalArgumentException when targetSize is zero")
        void zeroTargetSize_throws() {
            assertThatThrownBy(() -> new PageCollector<>(0))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("throws IllegalArgumentException when targetSize is negative")
        void negativeTargetSize_throws() {
            assertThatThrownBy(() -> new PageCollector<>(-1))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("accepts targetSize of 1")
        void targetSizeOne_accepted() {
            assertThatCode(() -> new PageCollector<>(1)).doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("isLast flag")
    class IsLast {

        @Test
        @DisplayName("isLast is true when stream has fewer items than targetSize")
        void fewerItemsThanTarget_isLastTrue() {
            Page<Integer> page = collect(List.of(1, 2), 5);

            assertThat(page.getIsLast()).isTrue();
        }

        @Test
        @DisplayName("isLast is true when stream has exactly targetSize items")
        void exactlyTargetSizeItems_isLastTrue() {
            Page<Integer> page = collect(List.of(1, 2, 3), 3);

            assertThat(page.getIsLast()).isTrue();
        }

        @Test
        @DisplayName("isLast is false when stream has targetSize + 1 items (lookahead element present)")
        void targetSizePlusOne_isLastFalse() {
            // caller passes limit+1 to detect a next page
            Page<Integer> page = collect(List.of(1, 2, 3, 4), 3);

            assertThat(page.getIsLast()).isFalse();
        }

        @Test
        @DisplayName("isLast is false when stream has more than targetSize + 1 items")
        void moreItemsThanTargetPlusOne_isLastFalse() {
            Page<Integer> page = collect(List.of(1, 2, 3, 4, 5, 6), 3);

            assertThat(page.getIsLast()).isFalse();
        }
    }

    @Nested
    @DisplayName("content")
    class Content {

        @Test
        @DisplayName("returns an empty list when the stream is empty")
        void emptyStream_returnsEmptyContent() {
            Page<Integer> page = collect(List.of(), 5);

            assertThat(page.getContent()).isEmpty();
        }

        @Test
        @DisplayName("returns all items when count is below targetSize")
        void fewerItemsThanTarget_returnsAllItems() {
            Page<Integer> page = collect(List.of(10, 20), 5);

            assertThat(page.getContent()).containsExactly(10, 20);
        }

        @Test
        @DisplayName("returns exactly targetSize items when targetSize + 1 items are present")
        void targetSizePlusOne_dropsLookaheadElement() {
            Page<Integer> page = collect(List.of(1, 2, 3, 4), 3);

            assertThat(page.getContent()).hasSize(3).containsExactly(1, 2, 3);
        }

        @Test
        @DisplayName("preserves insertion order in returned content")
        void preservesOrder() {
            List<Integer> items = List.of(5, 3, 1, 4, 2, 99 /* lookahead */);
            Page<Integer> page = collect(items, 5);

            assertThat(page.getContent()).containsExactly(5, 3, 1, 4, 2);
        }

        @Test
        @DisplayName("content size never exceeds targetSize regardless of how many extra items are in the stream")
        void manyExtraItems_contentCappedAtTargetSize() {
            List<Integer> items = IntStream.rangeClosed(1, 100).boxed().toList();
            Page<Integer> page = collect(items, 10);

            assertThat(page.getContent()).hasSize(10);
        }
    }

    @Nested
    @DisplayName("targetSize = 1 edge case")
    class TargetSizeOne {

        @Test
        @DisplayName("single item: isLast true, content has one element")
        void singleItem_isLastTrueAndContentHasOneElement() {
            Page<Integer> page = collect(List.of(42), 1);

            assertThat(page.getIsLast()).isTrue();
            assertThat(page.getContent()).containsExactly(42);
        }

        @Test
        @DisplayName("two items: isLast false, content has one element (lookahead dropped)")
        void twoItems_isLastFalseAndLookaheadDropped() {
            Page<Integer> page = collect(List.of(42, 99), 1);

            assertThat(page.getIsLast()).isFalse();
            assertThat(page.getContent()).containsExactly(42);
        }
    }

    @Nested
    @DisplayName("type generality")
    class TypeGenerality {

        @Test
        @DisplayName("works with String elements")
        void worksWithStrings() {
            Page<String> page = Stream.of("a", "b", "c", "d")
                    .collect(new PageCollector<>(3));

            assertThat(page.getContent()).containsExactly("a", "b", "c");
            assertThat(page.getIsLast()).isFalse();
        }
    }
}
