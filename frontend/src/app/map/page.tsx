import type { Metadata } from "next";
import Link from "next/link";
import { getDiseases, getMap } from "@/lib/api";
import { MapControls } from "@/components/map/map-controls";
import { MapClient } from "@/components/map/map-client";

export const metadata: Metadata = { title: "Map" };

export default async function MapPage({
  searchParams,
}: {
  searchParams: Promise<{ disease?: string; metric?: string }>;
}) {
  const sp = await searchParams;
  const diseases = await getDiseases();
  const disease = sp.disease ?? diseases[0]?.slug ?? "mpox";
  const metric = sp.metric ?? "cases";
  const cells = await getMap(disease, metric);

  const top = [...cells]
    .filter((c) => c.value !== null)
    .sort((a, b) => (b.value ?? 0) - (a.value ?? 0))
    .slice(0, 10);

  return (
    <div className="mx-auto max-w-6xl px-4 py-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">World map</h1>
          <p className="mt-1 text-sm text-zinc-600 dark:text-zinc-400">
            Latest <span className="font-medium">{metric}</span> per country for{" "}
            <span className="font-medium">{disease}</span>.
          </p>
        </div>
        <MapControls diseases={diseases} disease={disease} metric={metric} />
      </div>

      <div className="mt-6">
        <MapClient cells={cells} />
      </div>

      <section className="mt-8">
        <h2 className="text-sm font-medium text-zinc-500">Top countries</h2>
        {top.length === 0 ? (
          <p className="mt-2 text-sm text-zinc-500">No data available for this selection.</p>
        ) : (
          <ul className="mt-2 divide-y divide-zinc-200 dark:divide-zinc-800">
            {top.map((c) => (
              <li key={c.iso3} className="flex justify-between py-2 text-sm">
                <Link href={`/trends?disease=${disease}&metric=${metric}&country=${c.iso3}`} className="hover:underline">
                  {c.country}
                </Link>
                <span className="tabular-nums text-zinc-600 dark:text-zinc-300">
                  {c.value?.toLocaleString()}
                </span>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}
