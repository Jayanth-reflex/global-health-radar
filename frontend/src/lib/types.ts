// Response types mirroring the tracker-service public API (camelCase JSON from Java records).

export interface Disease {
  slug: string;
  name: string;
  category: string | null;
  description: string | null;
}

export interface Country {
  iso3: string;
  iso2: string | null;
  name: string;
  region: string | null;
  whoRegion: string | null;
  population: number | null;
}

export interface MapCell {
  iso3: string;
  country: string;
  value: number | null;
  perCapita: number | null;
}

export interface TrendPoint {
  date: string; // ISO date
  value: number | null;
  perCapita: number | null;
}

export interface Outbreak {
  id: number;
  donId: string;
  title: string;
  summary: string | null;
  diseaseSlug: string | null;
  whoRegion: string | null;
  url: string | null;
  publishedAt: string | null; // ISO date-time
}

export interface Paged<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export function emptyPage<T>(): Paged<T> {
  return { content: [], page: 0, size: 0, totalElements: 0, totalPages: 0 };
}

// User (watchlist-service) types — /api/v1/me/**

export interface WatchlistItem {
  id: number;
  targetType: string; // 'disease' | 'country'
  targetRef: string;
}

export interface AlertPref {
  channel: string;
  enabled: boolean;
}

export interface NotificationItem {
  id: number;
  type: string;
  title: string;
  body: string | null;
  link: string | null;
  read: boolean;
  createdAt: string | null;
}
