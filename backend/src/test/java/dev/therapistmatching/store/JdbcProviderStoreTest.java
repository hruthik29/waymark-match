package dev.therapistmatching.store;

import static org.assertj.core.api.Assertions.assertThat;

import dev.therapistmatching.TestcontainersConfiguration;
import dev.therapistmatching.domain.Profiles.Provider;
import dev.therapistmatching.domain.Profiles.SessionFormat;
import dev.therapistmatching.domain.Profiles.TimeWindow;
import java.time.DayOfWeek;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Runs against real Postgres; skipped when Docker is not available. */
@Testcontainers(disabledWithoutDocker = true)
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class JdbcProviderStoreTest {

    @Autowired
    private ProviderStore store;

    @Test
    void saveReplacesAndRoundTrips() {
        UUID id = UUID.randomUUID();
        store.save(provider(id, 100, Set.of(new TimeWindow(DayOfWeek.MONDAY, 540, 600))));
        Provider updated = provider(id, 150, Set.of(new TimeWindow(DayOfWeek.FRIDAY, 600, 720)));
        store.save(updated);
        assertThat(store.findAll()).containsExactly(updated);
    }

    private static Provider provider(UUID id, int fee, Set<TimeWindow> availability) {
        return new Provider(
                id, "Demo", Set.of("anxiety", "grief"), Set.of("cbt"), Set.of("en"), Set.of(SessionFormat.VIDEO),
                availability, Set.of(), Set.of("nc"), fee, true);
    }
}
