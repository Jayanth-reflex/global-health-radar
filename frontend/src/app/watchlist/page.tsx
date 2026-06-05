"use client";

import { useCallback, useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { isSupabaseConfigured } from "@/lib/supabase/env";
import {
  addWatchlist,
  getAlertPrefs,
  listWatchlist,
  putAlertPrefs,
  removeWatchlist,
} from "@/lib/user-api";
import type { AlertPref, WatchlistItem } from "@/lib/types";

export default function WatchlistPage() {
  const [items, setItems] = useState<WatchlistItem[]>([]);
  const [prefs, setPrefs] = useState<AlertPref | null>(null);
  const [targetType, setTargetType] = useState("disease");
  const [targetRef, setTargetRef] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      const [list, pref] = await Promise.all([listWatchlist(), getAlertPrefs()]);
      setItems(list);
      setPrefs(pref);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Failed to load");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (isSupabaseConfigured) {
      void load();
    } else {
      setLoading(false);
    }
  }, [load]);

  async function onAdd(e: React.FormEvent) {
    e.preventDefault();
    if (!targetRef.trim()) return;
    try {
      await addWatchlist(targetType, targetRef.trim());
      setTargetRef("");
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to add");
    }
  }

  async function onToggle(enabled: boolean) {
    const updated = await putAlertPrefs(enabled);
    setPrefs(updated);
  }

  if (!isSupabaseConfigured) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16">
        <h1 className="text-2xl font-semibold tracking-tight">Watchlist</h1>
        <p className="mt-3 text-sm text-zinc-600 dark:text-zinc-400">Sign-in is not configured here.</p>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-2xl px-4 py-10">
      <h1 className="text-2xl font-semibold tracking-tight">Your watchlist</h1>

      {prefs && (
        <label className="mt-4 flex items-center gap-2 text-sm">
          <input type="checkbox" checked={prefs.enabled} onChange={(e) => void onToggle(e.target.checked)} />
          In-app alerts when a watched disease or country has a new outbreak
        </label>
      )}

      <form onSubmit={onAdd} className="mt-6 flex flex-wrap gap-2">
        <select
          value={targetType}
          onChange={(e) => setTargetType(e.target.value)}
          className="rounded-md border border-zinc-300 bg-white px-3 py-2 text-sm dark:border-zinc-700 dark:bg-zinc-900"
        >
          <option value="disease">Disease (slug)</option>
          <option value="country">Country (ISO3)</option>
        </select>
        <input
          value={targetRef}
          onChange={(e) => setTargetRef(e.target.value)}
          placeholder={targetType === "disease" ? "e.g. mpox" : "e.g. USA"}
          className="flex-1 rounded-md border border-zinc-300 px-3 py-2 text-sm dark:border-zinc-700 dark:bg-zinc-900"
        />
        <Button type="submit">Add</Button>
      </form>

      {error && <p className="mt-4 text-sm text-red-600">{error}</p>}

      {loading ? (
        <p className="mt-6 text-sm text-zinc-500">Loading…</p>
      ) : items.length === 0 ? (
        <p className="mt-6 text-sm text-zinc-500">Nothing watched yet.</p>
      ) : (
        <ul className="mt-6 divide-y divide-zinc-200 dark:divide-zinc-800">
          {items.map((item) => (
            <li key={item.id} className="flex items-center justify-between py-3 text-sm">
              <span>
                <span className="rounded bg-zinc-100 px-1.5 py-0.5 text-xs dark:bg-zinc-800">{item.targetType}</span>{" "}
                {item.targetRef}
              </span>
              <button
                onClick={() => void removeWatchlist(item.id).then(load)}
                className="text-zinc-500 hover:text-red-600"
              >
                Remove
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
