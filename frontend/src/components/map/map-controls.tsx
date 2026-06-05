"use client";

import { useRouter } from "next/navigation";
import type { Disease } from "@/lib/types";

const METRICS = ["cases", "deaths", "incidence", "positivity"];

export function MapControls({
  diseases,
  disease,
  metric,
}: {
  diseases: Disease[];
  disease: string;
  metric: string;
}) {
  const router = useRouter();

  function go(next: { disease?: string; metric?: string }) {
    const params = new URLSearchParams({ disease, metric, ...next });
    router.push(`/map?${params.toString()}`);
  }

  const selectClass =
    "rounded-md border border-zinc-300 bg-white px-3 py-2 text-sm dark:border-zinc-700 dark:bg-zinc-900";

  return (
    <div className="flex flex-wrap gap-3">
      <label className="flex items-center gap-2 text-sm">
        <span className="text-zinc-500">Disease</span>
        <select className={selectClass} value={disease} onChange={(e) => go({ disease: e.target.value })}>
          {diseases.length === 0 && <option value={disease}>{disease}</option>}
          {diseases.map((d) => (
            <option key={d.slug} value={d.slug}>
              {d.name}
            </option>
          ))}
        </select>
      </label>
      <label className="flex items-center gap-2 text-sm">
        <span className="text-zinc-500">Metric</span>
        <select className={selectClass} value={metric} onChange={(e) => go({ metric: e.target.value })}>
          {METRICS.map((m) => (
            <option key={m} value={m}>
              {m}
            </option>
          ))}
        </select>
      </label>
    </div>
  );
}
