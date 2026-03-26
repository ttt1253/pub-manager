import { ApiEnvelope } from "@/lib/types";

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number,
    public readonly code?: string,
  ) {
    super(message);
  }
}

export async function apiFetch<T>(input: string, init?: RequestInit): Promise<T> {
  const response = await fetch(input, {
    ...init,
    credentials: "include",
    headers: {
      "Content-Type": "application/json",
      ...(init?.headers ?? {}),
    },
    cache: "no-store",
  });

  let body: ApiEnvelope<T> | null = null;

  const contentType = response.headers.get("content-type") ?? "";
  if (contentType.includes("application/json")) {
    body = (await response.json()) as ApiEnvelope<T>;
  }

  if (!response.ok) {
    const message = body?.message ?? response.statusText ?? "Request failed";
    throw new ApiError(message, response.status, body?.code);
  }

  if (!body?.success) {
    throw new ApiError(body?.message ?? "API request failed", response.status, body?.code);
  }

  return body.data;
}

export function getErrorMessage(error: unknown, fallbackMessage: string): string {
  if (error instanceof ApiError) {
    const parts = [String(error.status)];
    if (error.code) {
      parts.push(error.code);
    }
    if (error.message) {
      parts.push(`- ${error.message}`);
    }
    return parts.join(" ");
  }

  return fallbackMessage;
}
