// @vitest-environment node
import { describe, it, expect } from "vitest";
import { mapCancelRunHttpResult } from "./server.js";

/**
 * MCP <-> HTTP parity for run cancellation.
 *
 * `studio.cancel_run` forwards to POST /runs/{run_id}/cancel and maps
 * the HTTP outcome onto the tool result. The contract pinned here is
 * the one the HTTP route already returns:
 *
 *   - accepted cancellation: HTTP 200 {acknowledged: true} becomes a
 *     successful tool result naming the run;
 *   - already-terminal run: HTTP 409 {code: "RUN_TERMINAL", ...}
 *     becomes a tool error carrying the same status and the same
 *     typed code, so an MCP client cannot mistake a finished run for
 *     a cancellation in progress;
 *   - any other typed refusal (202 CANCEL_UNKNOWN, 503
 *     CANCEL_REFUSED) likewise stays a tool error with its code
 *     intact instead of being reported as an acceptance.
 *
 * The HTTP side of this parity is pinned by the Kotlin
 * CancelRunEndpointTest; this file pins the MCP mapping against the
 * exact wire bodies that route emits.
 */
describe("studio.cancel_run MCP<->HTTP parity", () => {
  const runId = "11111111-1111-4111-8111-111111111111";

  it("accepted cancellation returns a successful result naming the run", () => {
    const result = mapCancelRunHttpResult(runId, 200, { acknowledged: true });
    expect(result.isError).not.toBe(true);
    const text = result.content[0]?.text ?? "";
    expect(text).toContain("200");
    expect(text).toContain(runId);
    expect(text).toContain('"acknowledged":true');
  });

  it("cancelling a terminal run returns the same typed 409 RUN_TERMINAL as HTTP", () => {
    const httpBody = {
      code: "RUN_TERMINAL",
      message: `run ${runId} is already terminal (SUCCEEDED) and cannot be cancelled`,
    };
    const result = mapCancelRunHttpResult(runId, 409, httpBody);
    expect(result.isError).toBe(true);
    const text = result.content[0]?.text ?? "";
    expect(text).toContain("409");
    expect(text).toContain('"code":"RUN_TERMINAL"');
  });

  it("a CANCEL_UNKNOWN refusal stays a tool error with its typed code", () => {
    const result = mapCancelRunHttpResult(runId, 202, {
      code: "CANCEL_UNKNOWN",
      message: "no live process for this run",
    });
    expect(result.isError).toBe(true);
    const text = result.content[0]?.text ?? "";
    expect(text).toContain("202");
    expect(text).toContain('"code":"CANCEL_UNKNOWN"');
  });

  it("a CANCEL_REFUSED refusal stays a tool error with its typed code", () => {
    const result = mapCancelRunHttpResult(runId, 503, {
      code: "CANCEL_REFUSED",
      message: "transport failure on cancel",
    });
    expect(result.isError).toBe(true);
    const text = result.content[0]?.text ?? "";
    expect(text).toContain("503");
    expect(text).toContain('"code":"CANCEL_REFUSED"');
  });
});
