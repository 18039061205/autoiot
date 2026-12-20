package com.autoiot.common;

public final class PageBounds {

    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;

    private PageBounds() {
    }

    public static int pageNum(Integer value) {
        return value == null || value < 1 ? 1 : value;
    }

    public static int pageSize(Integer value) {
        if (value == null || value < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(value, MAX_PAGE_SIZE);
    }
}
