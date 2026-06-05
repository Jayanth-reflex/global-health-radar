import {
  Country,
  Disease,
  emptyPage,
  MapCell,
  Outbreak,
  Paged,
  TrendPoint,
} from "@/lib/types";

const BASE = process.env.NEXT_PUBLIC_API_BASE;

/**
 * Fetches JSON from the gateway with ISR caching. Returns {@code fallback} when the API base is
 * unset (e.g. during build with no backend) or the request fails, so public pages still render.
 */
async function getJson<T>(path: string, revalidate: number, fallback: T): Promise<T> {
  if (!BASE) {
    return fallback;
  }
  try {
    const res = await fetch(`${BASE}${path}`, { next: { revalidate } });
    if (!res.ok) {
      return fallback;
    }
    return (await res.json()) as T;
  } catch {
    return fallback;
  }
}

function query(params: Record<string, string | number | undefined>): string {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== "") {
      search.set(key, String(value));
    }
  }
  const qs = search.toString();
  return qs ? `?${qs}` : "";
}

export function getDiseases(): Promise<Disease[]> {
  return getJson<Disease[]>("/api/v1/diseases", 3600, []);
}

export function getCountries(): Promise<Country[]> {
  return getJson<Country[]>("/api/v1/countries", 3600, []);
}

export function getMap(disease: string, metric: string): Promise<MapCell[]> {
  return getJson<MapCell[]>(`/api/v1/map${query({ disease, metric })}`, 600, []);
}

export function getTrends(params: {
  disease: string;
  metric: string;
  from: string;
  to: string;
  country?: string;
}): Promise<TrendPoint[]> {
  return getJson<TrendPoint[]>(`/api/v1/trends${query(params)}`, 600, []);
}

export function getOutbreaks(params: {
  disease?: string;
  region?: string;
  since?: string;
  page?: number;
  size?: number;
}): Promise<Paged<Outbreak>> {
  return getJson<Paged<Outbreak>>(`/api/v1/outbreaks${query(params)}`, 300, emptyPage<Outbreak>());
}
