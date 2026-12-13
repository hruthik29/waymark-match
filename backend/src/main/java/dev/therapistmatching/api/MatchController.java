package dev.therapistmatching.api;

import dev.therapistmatching.domain.MatchEngine;
import dev.therapistmatching.domain.Profiles.ClientNeeds;
import dev.therapistmatching.domain.Profiles.Provider;
import dev.therapistmatching.domain.Profiles.SessionFormat;
import dev.therapistmatching.domain.Profiles.TimeWindow;
import dev.therapistmatching.store.ProviderStore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.DayOfWeek;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/v1")
class MatchController {

    record Window(
            @NotNull DayOfWeek day, @Min(0) @Max(1439) int startMinute, @Min(1) @Max(1440) int endMinute) {
        @AssertTrue(message = "startMinute must be before endMinute")
        boolean isOrdered() {
            return startMinute < endMinute;
        }

        TimeWindow toDomain() {
            return new TimeWindow(day, startMinute, endMinute);
        }
    }

    record MatchRequest(
            @Size(max = 20) Set<@NotBlank String> concerns,
            @Size(max = 20) Set<@NotBlank String> languages,
            Set<@NotNull SessionFormat> formats,
            @Size(max = 50) Set<@Valid @NotNull Window> availability,
            @Size(max = 20) Set<@NotBlank String> preferredApproaches,
            String insurance,
            @PositiveOrZero Integer maxFee,
            @NotBlank String licenseRegion,
            @Min(15) @Max(180) Integer sessionMinutes,
            @Min(1) @Max(50) Integer limit) {}

    record ProviderRequest(
            @NotBlank @Size(max = 200) String displayName,
            Set<@NotBlank String> specialties,
            Set<@NotBlank String> approaches,
            Set<@NotBlank String> languages,
            Set<@NotNull SessionFormat> formats,
            Set<@Valid @NotNull Window> availability,
            Set<@NotBlank String> acceptedInsurance,
            Set<@NotBlank String> licenseRegions,
            @PositiveOrZero int fee,
            boolean acceptingClients) {}

    private final MatchEngine engine = new MatchEngine();
    private final ProviderStore providers;
    private final byte[] adminKey;

    MatchController(ProviderStore providers, @Value("${app.admin-key:}") String adminKey) {
        this.providers = providers;
        this.adminKey = adminKey.getBytes(StandardCharsets.UTF_8);
    }

    /** Stateless on purpose: client needs are sensitive, so they are neither stored nor logged. */
    @PostMapping("/matches")
    MatchEngine.Result match(@Valid @RequestBody MatchRequest request) {
        ClientNeeds needs = new ClientNeeds(
                terms(request.concerns()),
                terms(request.languages()),
                request.formats(),
                windows(request.availability()),
                terms(request.preferredApproaches()),
                term(request.insurance()),
                request.maxFee(),
                term(request.licenseRegion()),
                request.sessionMinutes() == null ? 50 : request.sessionMinutes());
        return engine.match(needs, providers.findAll(), request.limit() == null ? 10 : request.limit());
    }

    @PutMapping("/providers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void save(
            @PathVariable UUID id,
            @RequestHeader(name = "X-Admin-Key", defaultValue = "") String key,
            @Valid @RequestBody ProviderRequest request) {
        if (adminKey.length == 0 || !MessageDigest.isEqual(adminKey, key.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "a valid X-Admin-Key is required");
        }
        providers.save(new Provider(
                id,
                request.displayName().strip(),
                terms(request.specialties()),
                terms(request.approaches()),
                terms(request.languages()),
                request.formats(),
                windows(request.availability()),
                terms(request.acceptedInsurance()),
                terms(request.licenseRegions()),
                request.fee(),
                request.acceptingClients()));
    }

    private static Set<String> terms(Set<String> values) {
        return values == null
                ? Set.of()
                : values.stream().map(MatchController::term).collect(Collectors.toSet());
    }

    private static String term(String value) {
        return value == null || value.isBlank() ? null : value.strip().toLowerCase(Locale.ROOT);
    }

    private static Set<TimeWindow> windows(Set<Window> values) {
        return values == null ? Set.of() : values.stream().map(Window::toDomain).collect(Collectors.toSet());
    }
}
