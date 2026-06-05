"use client";

import Map, { Layer, NavigationControl, Source } from "react-map-gl/maplibre";
import type { ExpressionSpecification, FillLayerSpecification } from "maplibre-gl";
import "maplibre-gl/dist/maplibre-gl.css";
import { colorFor, NO_DATA_COLOR, RAMP } from "@/lib/colors";
import type { MapCell } from "@/lib/types";

// Free MapLibre demo style (no API key / paid tiles).
const MAP_STYLE = "https://demotiles.maplibre.org/style.json";
// World country polygons with an ISO3 property; override via env if desired.
const COUNTRIES_GEOJSON =
  process.env.NEXT_PUBLIC_COUNTRIES_GEOJSON ??
  "https://raw.githubusercontent.com/datasets/geo-countries/master/data/countries.geojson";
const ISO3_PROPERTY = "ISO3166-1-Alpha-3";

function fillColorExpression(cells: MapCell[]): ExpressionSpecification | null {
  const max = Math.max(0, ...cells.map((c) => c.value ?? 0));
  const pairs: (string)[] = [];
  for (const cell of cells) {
    const color = colorFor(cell.value, max);
    if (color) {
      pairs.push(cell.iso3, color);
    }
  }
  if (pairs.length === 0) {
    return null;
  }
  // ["match", ["get", ISO3], iso, color, ..., defaultColor]
  return ["match", ["get", ISO3_PROPERTY], ...pairs, NO_DATA_COLOR] as unknown as ExpressionSpecification;
}

export function MapView({ cells }: { cells: MapCell[] }) {
  const fillColor = fillColorExpression(cells);
  const paint: FillLayerSpecification["paint"] = {
    "fill-color": fillColor ?? NO_DATA_COLOR,
    "fill-opacity": 0.75,
    "fill-outline-color": "#94a3b8",
  };

  return (
    <div className="relative h-[70vh] w-full overflow-hidden rounded-lg border border-zinc-200 dark:border-zinc-800">
      <Map
        initialViewState={{ longitude: 10, latitude: 25, zoom: 1.3 }}
        mapStyle={MAP_STYLE}
        style={{ width: "100%", height: "100%" }}
      >
        <NavigationControl position="top-right" />
        {fillColor && (
          <Source id="countries" type="geojson" data={COUNTRIES_GEOJSON}>
            <Layer id="country-fill" type="fill" paint={paint} />
          </Source>
        )}
      </Map>
      <Legend />
    </div>
  );
}

function Legend() {
  return (
    <div className="absolute bottom-3 left-3 rounded-md bg-white/90 p-2 text-xs shadow dark:bg-zinc-900/90">
      <div className="mb-1 font-medium">Lower → higher</div>
      <div className="flex">
        {RAMP.map((color) => (
          <span key={color} style={{ backgroundColor: color }} className="h-3 w-6" />
        ))}
      </div>
      <div className="mt-1 text-zinc-500">Data: OWID / WHO · MapLibre</div>
    </div>
  );
}
