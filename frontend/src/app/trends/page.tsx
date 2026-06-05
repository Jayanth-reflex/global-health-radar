import type { Metadata } from "next";

export const metadata: Metadata = { title: "Trends" };

export default function TrendsPage() {
  return (
    <div className="mx-auto max-w-6xl px-4 py-10">
      <h1 className="text-2xl font-semibold tracking-tight">Trends</h1>
      <p className="mt-2 text-sm text-zinc-600 dark:text-zinc-400">Time-series charts — coming in this phase.</p>
    </div>
  );
}
