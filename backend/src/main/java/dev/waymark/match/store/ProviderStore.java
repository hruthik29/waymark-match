package dev.waymark.match.store;

import dev.waymark.match.domain.Profiles.Provider;
import java.util.List;

public interface ProviderStore {

    List<Provider> findAll();

    /** Creates the provider, or replaces the one with the same id. */
    void save(Provider provider);
}
