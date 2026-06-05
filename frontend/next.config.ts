import type { NextConfig } from "next";
import path from "node:path";

const nextConfig: NextConfig = {
  // Pin the Turbopack workspace root to this app (a lockfile exists higher in the tree).
  turbopack: { root: path.join(import.meta.dirname) },
};

export default nextConfig;
