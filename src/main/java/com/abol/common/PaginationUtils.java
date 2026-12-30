package com.abol.common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Shared pagination helper reused by both student and organization listing pages.
 */
public final class PaginationUtils {

    private PaginationUtils() {
    }

    /**
     * Slices a list into a single safe page and calculates page bounds.
     */
    public static <T> PageResult<T> paginate(List<T> source, int requestedPage, int pageSize) {
        List<T> safeSource = source == null ? Collections.emptyList() : source;
        int safePageSize = Math.max(1, pageSize);
        int totalItems = safeSource.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / safePageSize));
        int currentPage = Math.max(1, Math.min(requestedPage, totalPages));

        int startIndex = (currentPage - 1) * safePageSize;
        int endIndex = Math.min(startIndex + safePageSize, totalItems);
        List<T> pageItems = startIndex < totalItems
                ? new ArrayList<>(safeSource.subList(startIndex, endIndex))
                : new ArrayList<>();

        return new PageResult<>(pageItems, currentPage, totalPages, totalItems);
    }

    /**
     * Immutable result of paginating a list.
     */
    public static final class PageResult<T> {
        private final List<T> items;
        private final int currentPage;
        private final int totalPages;
        private final int totalItems;

        public PageResult(List<T> items, int currentPage, int totalPages, int totalItems) {
            this.items = Collections.unmodifiableList(new ArrayList<>(items));
            this.currentPage = currentPage;
            this.totalPages = totalPages;
            this.totalItems = totalItems;
        }

        public List<T> getItems() {
            return items;
        }

        public int getCurrentPage() {
            return currentPage;
        }

        public int getTotalPages() {
            return totalPages;
        }

        public int getTotalItems() {
            return totalItems;
        }
    }
}
