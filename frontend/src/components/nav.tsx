import Link from "next/link";
import { AuthStatus } from "@/components/auth-status";
import { NotificationsBell } from "@/components/notifications-bell";

const links = [
  { href: "/map", label: "Map" },
  { href: "/outbreaks", label: "Outbreaks" },
  { href: "/trends", label: "Trends" },
  { href: "/watchlist", label: "Watchlist" },
];

export function Nav() {
  return (
    <header className="border-b border-zinc-200 dark:border-zinc-800">
      <nav className="mx-auto flex max-w-6xl items-center justify-between px-4 py-3">
        <Link href="/" className="font-semibold tracking-tight">
          Global Health Radar
        </Link>
        <div className="flex items-center gap-5 text-sm text-zinc-600 dark:text-zinc-300">
          <ul className="flex gap-5">
            {links.map((link) => (
              <li key={link.href}>
                <Link href={link.href} className="hover:text-zinc-900 dark:hover:text-zinc-50">
                  {link.label}
                </Link>
              </li>
            ))}
          </ul>
          <NotificationsBell />
          <AuthStatus />
        </div>
      </nav>
    </header>
  );
}
