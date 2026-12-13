package dev.therapistmatching.domain;

import java.time.DayOfWeek;
import java.util.Set;
import java.util.UUID;

/** Domain inputs. Collections are copied so scoring always works on immutable data. */
public final class Profiles {

    private Profiles() {}

    public enum SessionFormat {
        IN_PERSON,
        VIDEO,
        PHONE
    }

    /** Half-open interval [startMinute, endMinute) within one day, in the clinic's time zone. */
    public record TimeWindow(DayOfWeek day, int startMinute, int endMinute) {
        public TimeWindow {
            if (day == null || startMinute < 0 || endMinute > 24 * 60 || startMinute >= endMinute) {
                throw new IllegalArgumentException("window must be a non-empty range within one day");
            }
        }

        public int overlapMinutes(TimeWindow other) {
            if (day != other.day) {
                return 0;
            }
            return Math.max(0, Math.min(endMinute, other.endMinute) - Math.max(startMinute, other.startMinute));
        }
    }

    /** What a client needs. Empty sets and nulls mean "no requirement". */
    public record ClientNeeds(
            Set<String> concerns,
            Set<String> languages,
            Set<SessionFormat> formats,
            Set<TimeWindow> availability,
            Set<String> preferredApproaches,
            String insurance,
            Integer maxFee,
            String licenseRegion,
            int sessionMinutes) {
        public ClientNeeds {
            concerns = copy(concerns);
            languages = copy(languages);
            formats = copy(formats);
            availability = copy(availability);
            preferredApproaches = copy(preferredApproaches);
            if (sessionMinutes <= 0) {
                throw new IllegalArgumentException("sessionMinutes must be positive");
            }
        }
    }

    public record Provider(
            UUID id,
            String displayName,
            Set<String> specialties,
            Set<String> approaches,
            Set<String> languages,
            Set<SessionFormat> formats,
            Set<TimeWindow> availability,
            Set<String> acceptedInsurance,
            Set<String> licenseRegions,
            int fee,
            boolean acceptingClients) {
        public Provider {
            specialties = copy(specialties);
            approaches = copy(approaches);
            languages = copy(languages);
            formats = copy(formats);
            availability = copy(availability);
            acceptedInsurance = copy(acceptedInsurance);
            licenseRegions = copy(licenseRegions);
        }
    }

    private static <T> Set<T> copy(Set<T> values) {
        return values == null ? Set.of() : Set.copyOf(values);
    }
}
