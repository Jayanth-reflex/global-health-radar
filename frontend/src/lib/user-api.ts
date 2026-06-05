import { createClient } from "@/lib/supabase/client";
import type { AlertPref, NotificationItem, WatchlistItem } from "@/lib/types";

const BASE = process.env.NEXT_PUBLIC_API_BASE;

async function accessToken(): Promise<string | null> {
  const { data } = await createClient().auth.getSession();
  return data.session?.access_token ?? null;
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const token = await accessToken();
  if (!token) {
    throw new Error("Not signed in");
  }
  const res = await fetch(`${BASE}${path}`, {
    ...init,
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${token}`,
      ...init?.headers,
    },
  });
  if (!res.ok) {
    throw new Error(`Request failed: ${res.status}`);
  }
  if (res.status === 204) {
    return undefined as T;
  }
  return (await res.json()) as T;
}

export const listWatchlist = () => request<WatchlistItem[]>("/api/v1/me/watchlist");

export const addWatchlist = (targetType: string, targetRef: string) =>
  request<WatchlistItem>("/api/v1/me/watchlist", {
    method: "POST",
    body: JSON.stringify({ targetType, targetRef }),
  });

export const removeWatchlist = (id: number) =>
  request<void>(`/api/v1/me/watchlist/${id}`, { method: "DELETE" });

export const getAlertPrefs = () => request<AlertPref>("/api/v1/me/alert-prefs");

export const putAlertPrefs = (enabled: boolean) =>
  request<AlertPref>("/api/v1/me/alert-prefs", {
    method: "PUT",
    body: JSON.stringify({ enabled }),
  });

export const listNotifications = () => request<NotificationItem[]>("/api/v1/me/notifications");

export const markNotificationRead = (id: number) =>
  request<void>(`/api/v1/me/notifications/${id}/read`, { method: "POST" });
