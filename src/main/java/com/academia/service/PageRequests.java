package com.academia.service;

import com.academia.exception.InvalidPageRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

final class PageRequests {
    static final int MAX_PAGE_SIZE = 100;

    private PageRequests() {
    }

    static PageRequest of(int page, int size, Sort sort) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidPageRequestException();
        }
        return PageRequest.of(page, size, sort);
    }
}
