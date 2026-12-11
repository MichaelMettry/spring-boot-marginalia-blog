import { AxiosError, type InternalAxiosRequestConfig } from "axios";
import { describe, expect, it } from "vitest";
import { ApiError, toApiError, tokenStore } from "./apiService";

function axiosFailure(status: number, data: unknown): AxiosError {
  const config = { headers: {} } as InternalAxiosRequestConfig;
  return new AxiosError("Request failed", "ERR_BAD_REQUEST", config, null, {
    status,
    statusText: "",
    headers: {},
    config,
    data,
  });
}

describe("toApiError", () => {
  it("reads the server's message and field errors", () => {
    const error = toApiError(
      axiosFailure(400, {
        status: 400,
        message: "Please correct the highlighted fields",
        errors: [{ field: "title", message: "Title must be between 3 and 200 characters" }],
      }),
    );
    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(400);
    expect(error.message).toBe("Please correct the highlighted fields");
    expect(error.fieldMessage("title")).toBe("Title must be between 3 and 200 characters");
    expect(error.fieldMessage("content")).toBeUndefined();
  });

  it("falls back to a generic message when the body is not ours", () => {
    const error = toApiError(axiosFailure(502, "<html>Bad gateway</html>"));
    expect(error.status).toBe(502);
    expect(error.message).toBe("Something went wrong");
    expect(error.errors).toEqual([]);
  });

  it("explains when the server cannot be reached", () => {
    const networkError = new AxiosError("Network Error", "ERR_NETWORK");
    const error = toApiError(networkError);
    expect(error.status).toBe(0);
    expect(error.message).toMatch(/cannot reach the server/i);
  });

  it("passes an ApiError through unchanged", () => {
    const original = new ApiError(409, "Conflict");
    expect(toApiError(original)).toBe(original);
  });

  it("wraps unexpected values", () => {
    expect(toApiError(new Error("boom")).message).toBe("boom");
    expect(toApiError("weird").message).toBe("Something went wrong");
  });
});

describe("tokenStore", () => {
  it("stores, reads and clears the token", () => {
    expect(tokenStore.get()).toBeNull();
    tokenStore.set("abc");
    expect(tokenStore.get()).toBe("abc");
    tokenStore.clear();
    expect(tokenStore.get()).toBeNull();
  });
});
