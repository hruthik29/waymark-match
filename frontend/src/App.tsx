import { type FormEvent, useState } from "react";
import { type Day, DAYS, findMatches, type Format, type Match, type MatchResult } from "./api";

const CONCERNS = ["anxiety", "depression", "grief", "relationships", "stress", "trauma"];
const APPROACHES = ["cbt", "emdr", "family systems", "mindfulness", "psychodynamic"];
const LANGUAGES = ["english", "hindi", "spanish", "telugu"];
const FORMATS: Format[] = ["VIDEO", "IN_PERSON", "PHONE"];
const REGIONS = ["nc", "sc", "va"];
const PLANS = ["plan a", "plan b"];

const LABELS: Record<string, string> = {
  cbt: "CBT",
  emdr: "EMDR",
  IN_PERSON: "In person",
  CONCERNS: "Concerns",
  APPROACH: "Approach",
  SCHEDULE: "Schedule",
  NOT_ACCEPTING_CLIENTS: "not accepting clients",
  NOT_LICENSED_IN_REGION: "not licensed in your state",
  NO_RELEVANT_SPECIALTY: "not specialised in your concerns",
  NO_SHARED_LANGUAGE: "no shared language",
  NO_SHARED_FORMAT: "no shared session format",
  NO_USABLE_TIME: "no time in common",
  NOT_AFFORDABLE: "outside your budget or plan",
};

const label = (value: string) =>
  LABELS[value] ?? value.charAt(0).toUpperCase() + value.slice(1).toLowerCase();

function Choices<T extends string>(props: {
  legend: string;
  options: readonly T[];
  selected: T[];
  onChange: (next: T[]) => void;
}) {
  const { legend, options, selected, onChange } = props;
  return (
    <fieldset>
      <legend>{legend}</legend>
      <div className="choices">
        {options.map((option) => (
          <label key={option} className="choice">
            <input
              type="checkbox"
              checked={selected.includes(option)}
              onChange={(event) =>
                onChange(
                  event.target.checked ? [...selected, option] : selected.filter((item) => item !== option),
                )
              }
            />
            <span>{label(option)}</span>
          </label>
        ))}
      </div>
    </fieldset>
  );
}

function MatchCard({ match }: { match: Match }) {
  return (
    <li className="match">
      <header>
        <h3>{match.displayName}</h3>
        <strong>{Math.round(match.score * 100)} / 100</strong>
      </header>
      {match.factors.length === 0 && <p>Meets every requirement you set.</p>}
      <dl>
        {match.factors.map((factor) => (
          <div key={factor.factor} className="factor">
            <dt>{label(factor.factor)}</dt>
            <dd>
              <span className="bar" aria-hidden="true">
                <span style={{ width: `${factor.value * 100}%` }} />
              </span>
              <span>{factor.reason}</span>
              <span className="points">
                {(factor.contribution * 100).toFixed(0)} of {(factor.weight * 100).toFixed(0)} points
              </span>
            </dd>
          </div>
        ))}
      </dl>
    </li>
  );
}

export function App() {
  const [concerns, setConcerns] = useState<string[]>(["anxiety"]);
  const [approaches, setApproaches] = useState<string[]>([]);
  const [languages, setLanguages] = useState<string[]>(["english"]);
  const [formats, setFormats] = useState<Format[]>(["VIDEO"]);
  const [days, setDays] = useState<Day[]>([]);
  const [region, setRegion] = useState("nc");
  const [insurance, setInsurance] = useState("");
  const [maxFee, setMaxFee] = useState("");
  const [result, setResult] = useState<MatchResult | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setLoading(true);
    setError(null);
    try {
      setResult(
        await findMatches({
          concerns,
          languages,
          formats,
          preferredApproaches: approaches,
          availability: days.map((day) => ({ day, startMinute: 480, endMinute: 1200 })),
          insurance: insurance || null,
          maxFee: maxFee === "" ? null : Number(maxFee),
          licenseRegion: region,
        }),
      );
    } catch (cause) {
      setResult(null);
      setError(cause instanceof TypeError || !(cause instanceof Error) ? "Can't reach the matching service." : cause.message);
    } finally {
      setLoading(false);
    }
  }

  const excluded = Object.entries(result?.excluded ?? {});

  return (
    <main>
      <section className="intro">
        <h1>Therapist Matching</h1>
        <p>Find a therapist, and see exactly why each one was suggested.</p>
        <p className="note">Demo with fictional providers. Your answers aren't saved.</p>
      </section>

      <form onSubmit={submit}>
        <Choices legend="What would you like help with?" options={CONCERNS} selected={concerns} onChange={setConcerns} />
        <Choices legend="Preferred approach (optional)" options={APPROACHES} selected={approaches} onChange={setApproaches} />
        <Choices legend="Languages" options={LANGUAGES} selected={languages} onChange={setLanguages} />
        <Choices legend="Session format" options={FORMATS} selected={formats} onChange={setFormats} />
        <Choices legend="Days you're free, 8 am to 8 pm (optional)" options={DAYS} selected={days} onChange={setDays} />
        <div className="row">
          <label>
            State
            <select value={region} onChange={(event) => setRegion(event.target.value)}>
              {REGIONS.map((value) => (
                <option key={value} value={value}>
                  {value.toUpperCase()}
                </option>
              ))}
            </select>
          </label>
          <label>
            Insurance
            <select value={insurance} onChange={(event) => setInsurance(event.target.value)}>
              <option value="">Paying myself</option>
              {PLANS.map((value) => (
                <option key={value} value={value}>
                  {label(value)}
                </option>
              ))}
            </select>
          </label>
          <label>
            Most you'd pay per session ($)
            <input type="number" min="0" step="1" value={maxFee} onChange={(event) => setMaxFee(event.target.value)} />
          </label>
        </div>
        <button type="submit" disabled={loading}>
          {loading ? "Finding matches…" : "Find matches"}
        </button>
      </form>

      <section aria-live="polite" className="results">
        {error && (
          <p role="alert" className="error">
            {error}
          </p>
        )}
        {result && (
          <>
            <h2>
              {result.matches.length === 0
                ? "No one meets every requirement"
                : `${result.matches.length} ${result.matches.length === 1 ? "match" : "matches"}`}
            </h2>
            <ol>
              {result.matches.map((match) => (
                <MatchCard key={match.providerId} match={match} />
              ))}
            </ol>
            {excluded.length > 0 && (
              <div className="excluded">
                <h3>Why others were left out</h3>
                <ul>
                  {excluded.map(([reason, count]) => (
                    <li key={reason}>
                      {count} {label(reason)}
                    </li>
                  ))}
                </ul>
                <p className="note">One provider can be counted under several reasons.</p>
              </div>
            )}
          </>
        )}
      </section>
    </main>
  );
}
