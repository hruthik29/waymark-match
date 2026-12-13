package dev.therapistmatching;

import static org.assertj.core.api.Assertions.assertThat;

import dev.therapistmatching.store.ProviderStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("demo")
class DemoModeTest {

    @Autowired
    private ProviderStore store;

    @Test
    void startsWithoutADatabase() {
        assertThat(store.findAll()).hasSize(6);
    }
}
