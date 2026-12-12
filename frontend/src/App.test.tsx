import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, test, vi } from "vitest";
import { App } from "./App";

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

function respond(status: number, body: unknown) {
  const fetchMock = vi.fn(async (_url: string, _init: RequestInit) => new Response(JSON.stringify(body), { status }));
  vi.stubGlobal("fetch", fetchMock);
  return fetchMock;
}

test("sends the chosen needs and explains each match", async () => {
  const fetchMock = respond(200, {
    matches: [
      {
        providerId: "1",
        displayName: "Sample Provider A",
        score: 0.5,
        factors: [
          { factor: "CONCERNS", value: 0.5, weight: 1, contribution: 0.5, reason: "covers 1 of 2: anxiety" },
        ],
      },
    ],
    excluded: { NOT_AFFORDABLE: 2 },
  });
  render(<App />);
  await userEvent.click(screen.getByLabelText("Grief"));
  await userEvent.click(screen.getByRole("button", { name: "Find matches" }));

  expect(await screen.findByText("Sample Provider A")).toBeTruthy();
  expect(screen.getByText("50 / 100")).toBeTruthy();
  expect(screen.getByText("covers 1 of 2: anxiety")).toBeTruthy();
  expect(screen.getByText("2 outside your budget or plan")).toBeTruthy();
  const sent = JSON.parse(fetchMock.mock.calls[0]![1].body as string);
  expect(sent.concerns).toEqual(["anxiety", "grief"]);
  expect(sent.maxFee).toBeNull();
});

test("shows an understandable message when the service fails", async () => {
  respond(500, {});
  render(<App />);
  await userEvent.click(screen.getByRole("button", { name: "Find matches" }));
  expect((await screen.findByRole("alert")).textContent).toContain("isn't available right now");
});

test("explains an empty result", async () => {
  respond(200, { matches: [], excluded: { NO_USABLE_TIME: 1 } });
  render(<App />);
  await userEvent.click(screen.getByRole("button", { name: "Find matches" }));
  expect(await screen.findByText("No one meets every requirement")).toBeTruthy();
  expect(screen.getByText("1 no time in common")).toBeTruthy();
});
