import { authClient } from "./auth-client";

export async function getBearerToken(): Promise<string | null> {
  const { data } = await authClient.token();
  return data?.token ?? null;
}

export async function apiFetch<T>(url: string, init?: RequestInit): Promise<T> {
  const token = await getBearerToken();
  if (!token) {
    throw new Error("Not authenticated");
  }

  const headers = new Headers(init?.headers);
  headers.set("Content-Type", "application/json");
  headers.set("Authorization", `Bearer ${token}`);

  const response = await fetch(url, { ...init, headers });
  if (!response.ok) {
    throw new Error(`Request failed: ${response.status} ${response.statusText}`);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return response.json() as Promise<T>;
}
