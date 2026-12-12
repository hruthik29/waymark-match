export const DAYS = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"] as const;
export type Day = (typeof DAYS)[number];
export type Format = "VIDEO" | "IN_PERSON" | "PHONE";

export interface MatchRequest {
  concerns: string[];
  languages: string[];
  formats: Format[];
  availability: { day: Day; startMinute: number; endMinute: number }[];
  preferredApproaches: string[];
  insurance: string | null;
  maxFee: number | null;
  licenseRegion: string;
}

export interface FactorScore {
  factor: "CONCERNS" | "APPROACH" | "SCHEDULE";
  value: number;
  weight: number;
  contribution: number;
  reason: string;
}

export interface Match {
  providerId: string;
  displayName: string;
  score: number;
  factors: FactorScore[];
}

export interface MatchResult {
  matches: Match[];
  excluded: Record<string, number>;
}

export async function findMatches(request: MatchRequest): Promise<MatchResult> {
  const response = await fetch("/v1/matches", {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify(request),
  });
  if (!response.ok) {
    throw new Error(
      response.status === 400
        ? "Some of those details aren't valid. Check them and try again."
        : "Matching isn't available right now. Try again in a moment.",
    );
  }
  return (await response.json()) as MatchResult;
}
