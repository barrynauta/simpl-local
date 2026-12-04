package eu.simpl.onboarding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.onboarding.web.ApiException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

/** D16 paging limits and the sort parameter. */
class PagingTest {

    private static final Map<String, String> FIELDS = Map.of("organization", "organization", "creationTimestamp", "createdAt");

    @Test
    void defaults() {
        Paging p = Paging.of(null, null, null, "creationTimestamp,DESC", FIELDS);
        assertThat(p.page()).isZero();
        assertThat(p.size()).isEqualTo(10);
        assertThat(p.sort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(p.sort().getOrderFor("id")).isNotNull();
    }

    @Test
    void limits() {
        assertThat(Paging.of("3", "100", null, "organization", FIELDS).size()).isEqualTo(100);
        assertThatThrownBy(() -> Paging.of("0", "101", null, "organization", FIELDS)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Paging.of("0", "0", null, "organization", FIELDS)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Paging.of("-1", "10", null, "organization", FIELDS)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Paging.of("x", "10", null, "organization", FIELDS)).isInstanceOf(ApiException.class);
    }

    @Test
    void springSplitSortIsRejoined() {
        Sort s = Paging.sort(new String[] {"organization", "DESC"}, "creationTimestamp", FIELDS);
        assertThat(s.getOrderFor("organization").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void severalSorts() {
        Sort s = Paging.sort(new String[] {"organization,ASC", "creationTimestamp,DESC"}, "organization", FIELDS);
        assertThat(s.getOrderFor("organization").isAscending()).isTrue();
        assertThat(s.getOrderFor("createdAt").isDescending()).isTrue();
    }

    @Test
    void unknownFieldOrDirectionIsRefused() {
        assertThatThrownBy(() -> Paging.sort(new String[] {"password,ASC"}, "organization", FIELDS))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Paging.sort(new String[] {"organization,UP"}, "organization", FIELDS))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Paging.sort(new String[] {"a,b,c"}, "organization", FIELDS))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void hugePageNumbersDoNotOverflowTheOffset() {
        Paging p = Paging.of("214748365", "100", null, "organization", FIELDS);
        assertThat(p.page()).isEqualTo(214748365);
        assertThat(p.pageRequest().getOffset()).isLessThanOrEqualTo(Integer.MAX_VALUE);
        assertThat(Paging.of("3", "10", null, "organization", FIELDS).pageRequest().getOffset()).isEqualTo(30);
    }
}
