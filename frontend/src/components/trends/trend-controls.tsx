"use client";

import { useRouter } from "next/navigation";
import type { Country, Disease } from "@/lib/types";

const METRICS = ["cases", "deaths", "incidence", "positivity"];

export function TrendControls({
  diseases,
  countries,
  state,
}: {
  diseases: Disease[];
  countries: Country[];
  state: { disease: string; metric: string; country: string; from: string; to: string };
}) {
  const router = useRouter();

  function go(next: Partial<typeof state>) {
    const merged = { ...state, ...next };
    const params = new URLSearchParams(merged);
    for (const [key, value] of [...params.entries()]) {
      if (!value) params.delete(key);
    }
    router.push(`/trends?${params.toString()}`);
  }

  const cls = "rounded-md border border-zinc-300 bg-white px-3 py-2 text-sm dark:border-zinc-700 dark:bg-zinc-900";

  return (
    <div className="flex flex-wrap gap-3">
      <select className={cls} value={state.disease} onChange={(e) => go({ disease: e.target.value })}>
        {diseases.length === 0 && <option value={state.disease}>{state.disease}</option>}
        {diseases.map((d) => (
          <option key={d.slug} value={d.slug}>{d.name}</option>
        ))}
      </select>
      <select className={cls} value={state.metric} onChange={(e) => go({ metric: e.target.value })}>
        {METRICS.map((m) => <option key={m} value={m}>{m}</option>)}
      </select>
      <select className={cls} value={state.country} onChange={(e) => go({ country: e.target.value })}>
        <option value="">Global</option>
        {countries.map((c) => (
          <option key={c.iso3} value={c.iso3}>{c.name}</option>
        ))}
      </select>
      <input type="date" className={cls} value={state.from} onChange={(e) => go({ from: e.target.value })} />
      <input type="date" className={cls} value={state.to} onChange={(e) => go({ to: e.target.value })} />
    </div>
  );
}
