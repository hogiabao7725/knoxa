package com.knoxa.backend.common.response;

import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Page;

public record PageResponse<T>(
		List<T> items,
		int page,
		int size,
		long totalElements,
		int totalPages,
		boolean hasNext) {

	public static <T> PageResponse<T> from(Page<T> page) {
		Objects.requireNonNull(page, "page must not be null");
		return new PageResponse<>(
				List.copyOf(page.getContent()),
				page.getNumber(),
				page.getSize(),
				page.getTotalElements(),
				page.getTotalPages(),
				page.hasNext());
	}
}
