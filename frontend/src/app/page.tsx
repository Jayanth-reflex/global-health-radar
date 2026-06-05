import Link from "next/link";

const features = [
  { href: "/map", title: "World map", body: "Choropleth of the latest metric per country for any tracked disease." },
  { href: "/outbreaks", title: "Outbreak feed", body: "The live WHO Disease Outbreak News feed, filterable by disease and region." },
  { href: "/trends", title: "Trends", body: "Per-disease, per-country time-series you can compare over a date range." },
  { href: "/watchlist", title: "Watchlist & alerts", body: "Sign in to watch diseases or countries and get in-app alerts on new outbreaks." },
];

export default function Home() {
  return (
    <div className="mx-auto max-w-6xl px-4 py-16">
      <section className="max-w-2xl">
        <h1 className="text-4xl font-semibold tracking-tight">Track diseases across the world</h1>
        <p className="mt-4 text-lg text-zinc-600 dark:text-zinc-300">
          Global Health Radar ingests open epidemiological data and authoritative outbreak alerts,
          then presents an interactive map, an outbreak feed, and trends — with optional watchlist alerts.
        </p>
      </section>
      <section className="mt-12 grid gap-4 sm:grid-cols-2">
        {features.map((feature) => (
          <Link
            key={feature.href}
            href={feature.href}
            className="rounded-lg border border-zinc-200 p-5 transition hover:border-zinc-400 dark:border-zinc-800 dark:hover:border-zinc-600"
          >
            <h2 className="font-medium">{feature.title}</h2>
            <p className="mt-1 text-sm text-zinc-600 dark:text-zinc-400">{feature.body}</p>
          </Link>
        ))}
      </section>
    </div>
  );
}
