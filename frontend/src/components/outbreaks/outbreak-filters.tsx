"use client";

import { useRouter } from "next/navigation";
import type { Disease } from "@/lib/types";

const REGIONS = ["AFR", "AMR", "EMR", "EUR", "SEAR", "WPR"];

export function OutbreakFilters({
  diseases,
  disease,
  region,
  since,
}: {
  diseases: Disease[];
  disease: string;
  region: string;
  since: string;
}) {
  const router = useRouter();

  function go(next: Record<string, string>) {
    const params = new URLSearchParams({ disease, region, since, ...next, page: "0" });
    for (const [key, value] of [...params.entries()]) {
      if (!value) params.delete(key);
    }
    router.push(`/outbreaks?${params.toString()}`);
  }

  const cls = "rounded-md border border-zinc-300 bg-white px-3 py-2 text-sm dark:border-zinc-700 dark:bg-zinc-900";

  return (
    <div className="flex flex-wrap gap-3">
      <select className={cls} value={disease} onChange={(e) => go({ disease: e.target.value })}>
        <option value="">All diseases</option>
        {diseases.map((d) => (
          <option key={d.slug} value={d.slug}>
            {d.name}
          </option>
        ))}
      </select>
      <select className={cls} value={region} onChange={(e) => go({ region: e.target.value })}>
        <option value="">All regions</option>
        {REGIONS.map((r) => (
          <option key={r} value={r}>
            {r}
          </option>
        ))}
      </select>
      <input
        type="date"
        className={cls}
        value={since ? since.slice(0, 10) : ""}
        onChange={(e) => go({ since: e.target.value ? `${e.target.value}T00:00:00Z` : "" })}
      />
    </div>
  );
}
