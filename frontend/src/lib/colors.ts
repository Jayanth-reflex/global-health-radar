// Sequential YlOrRd-style ramp for choropleth buckets.
export const RAMP = ["#fee5d9", "#fcae91", "#fb6a4a", "#de2d26", "#a50f15"] as const;
export const NO_DATA_COLOR = "#e5e7eb";

/** Bucketed color for a value relative to the dataset max; null for missing values. */
export function colorFor(value: number | null, max: number): string | null {
  if (value === null || max <= 0) {
    return null;
  }
  const ratio = value / max;
  const thresholds = [0.2, 0.4, 0.6, 0.8];
  let index = thresholds.findIndex((t) => ratio <= t);
  if (index === -1) {
    index = RAMP.length - 1;
  }
  return RAMP[index];
}
