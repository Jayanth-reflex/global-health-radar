import type { Metadata } from "next";
import Link from "next/link";
import { getDiseases, getOutbreaks } from "@/lib/api";
import { OutbreakFilters } from "@/components/outbreaks/outbreak-filters";

export const metadata: Metadata = { title: "Outbreaks" };

const SIZE = 20;

export default async function OutbreaksPage({
  searchParams,
}: {
  searchParams: Promise<{ disease?: string; region?: string; since?: string; page?: string }>;
}) {
  const sp = await searchParams;
  const disease = sp.disease ?? "";
  const region = sp.region ?? "";
  const since = sp.since ?? "";
  const page = Math.max(0, Number(sp.page ?? 0) || 0);

  const [diseases, feed] = await Promise.all([
    getDiseases(),
    getOutbreaks({ disease, region, since, page, size: SIZE }),
  ]);

  function pageHref(next: number) {
    const params = new URLSearchParams({ disease, region, since, page: String(next) });
    for (const [key, value] of [...params.entries()]) {
      if (!value) params.delete(key);
    }
    return `/outbreaks?${params.toString()}`;
  }

  return (
    <div className="mx-auto max-w-4xl px-4 py-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <h1 className="text-2xl font-semibold tracking-tight">Outbreak feed</h1>
        <OutbreakFilters diseases={diseases} disease={disease} region={region} since={since} />
      </div>

      {feed.content.length === 0 ? (
        <p className="mt-8 text-sm text-zinc-500">No outbreaks match these filters.</p>
      ) : (
        <ul className="mt-6 space-y-3">
          {feed.content.map((o) => (
            <li key={o.id} className="rounded-lg border border-zinc-200 p-4 dark:border-zinc-800">
              <div className="flex items-center gap-2 text-xs text-zinc-500">
                {o.diseaseSlug && <span className="rounded bg-zinc-100 px-1.5 py-0.5 dark:bg-zinc-800">{o.diseaseSlug}</span>}
                {o.whoRegion && <span>{o.whoRegion}</span>}
                {o.publishedAt && <span>{o.publishedAt.slice(0, 10)}</span>}
              </div>
              <h2 className="mt-1 font-medium">{o.title}</h2>
              {o.summary && <p className="mt-1 text-sm text-zinc-600 dark:text-zinc-400">{o.summary}</p>}
              {o.url && (
                <a
                  href={o.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="mt-2 inline-block text-sm text-blue-600 hover:underline dark:text-blue-400"
                >
                  WHO source ↗
                </a>
              )}
            </li>
          ))}
        </ul>
      )}

      <nav className="mt-8 flex items-center justify-between text-sm">
        {page > 0 ? (
          <Link href={pageHref(page - 1)} className="hover:underline">
            ← Newer
          </Link>
        ) : (
          <span className="text-zinc-400">← Newer</span>
        )}
        <span className="text-zinc-500">
          Page {feed.totalPages === 0 ? 0 : page + 1} of {feed.totalPages}
        </span>
        {page + 1 < feed.totalPages ? (
          <Link href={pageHref(page + 1)} className="hover:underline">
            Older →
          </Link>
        ) : (
          <span className="text-zinc-400">Older →</span>
        )}
      </nav>
    </div>
  );
}
