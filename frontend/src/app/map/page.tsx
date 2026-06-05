import type { Metadata } from "next";

export const metadata: Metadata = { title: "Map" };

export default function MapPage() {
  return (
    <div className="mx-auto max-w-6xl px-4 py-10">
      <h1 className="text-2xl font-semibold tracking-tight">World map</h1>
      <p className="mt-2 text-sm text-zinc-600 dark:text-zinc-400">Choropleth map — coming in this phase.</p>
    </div>
  );
}
