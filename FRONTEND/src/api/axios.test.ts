import { describe, expect, it, vi } from "vitest";
import { resolveApiBaseUrl } from "./axios";

describe("resolveApiBaseUrl", () => {
  it("uses VITE_API_BASE_URL and trims trailing slashes when configured", () => {
    expect(
      resolveApiBaseUrl("https://api.example.com///", "", true)
    ).toBe("https://api.example.com");
  });

  it("falls back to localhost:8080 only when a dev fallback is passed", () => {
    expect(
      resolveApiBaseUrl("", "http://localhost:8080", false)
    ).toBe("http://localhost:8080");
  });

  it("does not fall back to localhost in production builds when VITE_API_BASE_URL is missing", () => {
    const errorSpy = vi.spyOn(console, "error").mockImplementation(() => {});
    const result = resolveApiBaseUrl("", "", true);

    expect(result).toBe("");
    expect(result).not.toContain("localhost");
    expect(errorSpy).toHaveBeenCalled();
    errorSpy.mockRestore();
  });
});
