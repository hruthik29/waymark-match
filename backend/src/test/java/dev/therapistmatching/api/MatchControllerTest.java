package dev.therapistmatching.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.therapistmatching.domain.Profiles.Provider;
import dev.therapistmatching.store.ProviderStore;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class MatchControllerTest {

    private static final String PROVIDER_URL = "/v1/providers/00000000-0000-0000-0000-000000000001";
    private static final String PROVIDER = """
            {"displayName": "Demo Provider", "specialties": ["Anxiety"], "languages": ["EN"],
             "formats": ["VIDEO"], "licenseRegions": ["NC"], "fee": 120, "acceptingClients": true,
             "availability": [{"day": "MONDAY", "startMinute": 540, "endMinute": 660}]}
            """;

    private final List<Provider> saved = new ArrayList<>();
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = mvc("admin");
    }

    private MockMvc mvc(String adminKey) {
        ProviderStore store = new ProviderStore() {
            @Override
            public List<Provider> findAll() {
                return saved;
            }

            @Override
            public void save(Provider provider) {
                saved.add(provider);
            }
        };
        return MockMvcBuilders.standaloneSetup(new MatchController(store, adminKey)).build();
    }

    @Test
    void savedProviderIsMatchedIgnoringCase() throws Exception {
        mvc.perform(put(PROVIDER_URL).header("X-Admin-Key", "admin").contentType(MediaType.APPLICATION_JSON).content(PROVIDER))
                .andExpect(status().isNoContent());
        mvc.perform(post("/v1/matches").contentType(MediaType.APPLICATION_JSON).content("""
                        {"concerns": ["anxiety"], "languages": ["en"], "licenseRegion": "nc"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matches[0].displayName").value("Demo Provider"))
                .andExpect(jsonPath("$.matches[0].score").value(1.0))
                .andExpect(jsonPath("$.matches[0].factors[0].reason").value("covers 1 of 1: anxiety"));
    }

    @Test
    void providerWritesNeedTheAdminKey() throws Exception {
        mvc.perform(put(PROVIDER_URL).header("X-Admin-Key", "wrong").contentType(MediaType.APPLICATION_JSON).content(PROVIDER))
                .andExpect(status().isUnauthorized());
        mvc("").perform(put(PROVIDER_URL).contentType(MediaType.APPLICATION_JSON).content(PROVIDER))
                .andExpect(status().isUnauthorized());
        assertThat(saved).isEmpty();
    }

    @Test
    void invalidRequestsAreRejected() throws Exception {
        for (String body : List.of(
                "{}",
                "{\"licenseRegion\": \"nc\", \"limit\": 0}",
                "{\"licenseRegion\": \"nc\", \"availability\": [{\"day\": \"MONDAY\", \"startMinute\": 600, \"endMinute\": 600}]}")) {
            mvc.perform(post("/v1/matches").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
    }
}
