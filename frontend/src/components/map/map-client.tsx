"use client";

import dynamic from "next/dynamic";
import type { MapCell } from "@/lib/types";

// MapLibre needs the browser (window); load the map only on the client.
const MapView = dynamic(() => import("./map-view").then((m) => m.MapView), {
  ssr: false,
  loading: () => (
    <div className="flex h-[70vh] w-full items-center justify-center rounded-lg border border-zinc-200 text-sm text-zinc-500 dark:border-zinc-800">
      Loading map…
    </div>
  ),
});

export function MapClient({ cells }: { cells: MapCell[] }) {
  return <MapView cells={cells} />;
}
