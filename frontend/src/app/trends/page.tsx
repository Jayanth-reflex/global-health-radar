import type { Metadata } from "next";
import { getCountries, getDiseases, getTrends } from "@/lib/api";
import { TrendControls } from "@/components/trends/trend-controls";
import { TrendChart } from "@/components/trends/trend-chart";

export const metadata: Metadata = { title: "Trends" };

export default async function TrendsPage({
  searchParams,
}: {
  searchParams: Promise<{ disease?: string; metric?: string; country?: string; from?: string; to?: string }>;
}) {
  const sp = await searchParams;
  const diseases = await getDiseases();
  const disease = sp.disease ?? diseases[0]?.slug ?? "mpox";
  const metric = sp.metric ?? "cases";
  const country = sp.country ?? "";
  const from = sp.from ?? "2024-01-01";
  const to = sp.to ?? "2024-12-31";

  const [countries, points] = await Promise.all([
    getCountries(),
    getTrends({ disease, metric, from, to, country: country || undefined }),
  ]);

  return (
    <div className="mx-auto max-w-5xl px-4 py-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Trends</h1>
          <p className="mt-1 text-sm text-zinc-600 dark:text-zinc-400">
            {metric} for {disease} {country ? `in ${country}` : "(global)"} · {from} → {to}
          </p>
        </div>
        <TrendControls
          diseases={diseases}
          countries={countries}
          state={{ disease, metric, country, from, to }}
        />
      </div>
      <div className="mt-6">
        <TrendChart points={points} />
      </div>
    </div>
  );
}
