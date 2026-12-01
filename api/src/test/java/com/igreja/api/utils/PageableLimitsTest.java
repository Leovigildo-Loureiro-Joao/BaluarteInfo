package com.igreja.api.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PageableLimitsTest {

    @Test
    void capsPageSizeAtMaximum() {
        var pageable = PageableLimits.of(0, PageableLimits.MAX_PAGE_SIZE + 1);

        assertEquals(PageableLimits.MAX_PAGE_SIZE, pageable.getPageSize());
    }

    @Test
    void normalizesNonPositivePageAndSize() {
        var pageable = PageableLimits.of(-1, 0);

        assertEquals(0, pageable.getPageNumber());
        assertEquals(PageableLimits.DEFAULT_PAGE_SIZE, pageable.getPageSize());
    }
}
