package dev.therapistmatching.store;

import dev.therapistmatching.domain.Profiles.Provider;
import java.util.List;

public interface ProviderStore {

    List<Provider> findAll();

    /** Creates the provider, or replaces the one with the same id. */
    void save(Provider provider);
}
