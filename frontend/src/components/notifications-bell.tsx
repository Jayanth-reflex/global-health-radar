"use client";

import { useEffect, useState } from "react";
import { Bell } from "lucide-react";
import { createClient } from "@/lib/supabase/client";
import { isSupabaseConfigured } from "@/lib/supabase/env";
import { listNotifications, markNotificationRead } from "@/lib/user-api";
import type { NotificationItem } from "@/lib/types";

function mapRow(row: Record<string, unknown>): NotificationItem {
  return {
    id: Number(row.id),
    type: String(row.type ?? ""),
    title: String(row.title ?? ""),
    body: (row.body as string) ?? null,
    link: (row.link as string) ?? null,
    read: Boolean(row.read),
    createdAt: (row.created_at as string) ?? null,
  };
}

export function NotificationsBell() {
  const [items, setItems] = useState<NotificationItem[]>([]);
  const [enabled, setEnabled] = useState(false);
  const [open, setOpen] = useState(false);

  useEffect(() => {
    if (!isSupabaseConfigured) {
      return;
    }
    const supabase = createClient();
    let channelName: string | null = null;
    void (async () => {
      const { data } = await supabase.auth.getSession();
      if (!data.session) {
        return;
      }
      setEnabled(true);
      try {
        setItems(await listNotifications());
      } catch {
        // ignore — bell stays empty
      }
      channelName = "notifications";
      supabase
        .channel(channelName)
        .on(
          "postgres_changes",
          { event: "INSERT", schema: "app", table: "notification" },
          (payload) => setItems((prev) => [mapRow(payload.new as Record<string, unknown>), ...prev]),
        )
        .subscribe();
    })();
    return () => {
      void supabase.removeAllChannels();
    };
  }, []);

  if (!isSupabaseConfigured || !enabled) {
    return null;
  }

  const unread = items.filter((i) => !i.read).length;

  async function onOpenItem(item: NotificationItem) {
    if (!item.read) {
      try {
        await markNotificationRead(item.id);
        setItems((prev) => prev.map((x) => (x.id === item.id ? { ...x, read: true } : x)));
      } catch {
        // ignore
      }
    }
    if (item.link) {
      window.open(item.link, "_blank", "noopener");
    }
  }

  return (
    <div className="relative">
      <button onClick={() => setOpen((v) => !v)} className="relative" aria-label="Notifications">
        <Bell className="h-5 w-5" />
        {unread > 0 && (
          <span className="absolute -right-2 -top-2 rounded-full bg-red-600 px-1 text-[10px] text-white">
            {unread}
          </span>
        )}
      </button>
      {open && (
        <div className="absolute right-0 z-50 mt-2 w-80 rounded-md border border-zinc-200 bg-white p-2 shadow-lg dark:border-zinc-800 dark:bg-zinc-900">
          {items.length === 0 ? (
            <p className="p-2 text-sm text-zinc-500">No notifications.</p>
          ) : (
            <ul className="max-h-96 overflow-auto">
              {items.map((item) => (
                <li key={item.id}>
                  <button
                    onClick={() => void onOpenItem(item)}
                    className={`w-full rounded px-2 py-2 text-left text-sm hover:bg-zinc-100 dark:hover:bg-zinc-800 ${
                      item.read ? "text-zinc-500" : "font-medium"
                    }`}
                  >
                    {item.title}
                    {item.body && <span className="block text-xs text-zinc-500">{item.body}</span>}
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </div>
  );
}
