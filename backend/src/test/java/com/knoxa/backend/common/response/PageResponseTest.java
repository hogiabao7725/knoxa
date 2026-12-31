package com.knoxa.backend.common.response;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class PageResponseTest {

	@Test
	void from_copiesPageMetadataAndItems() {
		Page<String> page = new PageImpl<>(List.of("a", "b"), PageRequest.of(0, 2), 5);

		PageResponse<String> response = PageResponse.from(page);

		assertThat(response.items()).containsExactly("a", "b");
		assertThat(response.page()).isEqualTo(0);
		assertThat(response.size()).isEqualTo(2);
		assertThat(response.totalElements()).isEqualTo(5);
		assertThat(response.totalPages()).isEqualTo(3);
		assertThat(response.hasNext()).isTrue();
	}

	@Test
	void fromWithMapper_transformsItemsAndPreservesMetadata() {
		Page<Integer> page = new PageImpl<>(List.of(1, 2), PageRequest.of(1, 2), 4);

		PageResponse<String> response = PageResponse.from(page, value -> "item-" + value);

		assertThat(response.items()).containsExactly("item-1", "item-2");
		assertThat(response.page()).isEqualTo(1);
		assertThat(response.hasNext()).isFalse();
	}
}
