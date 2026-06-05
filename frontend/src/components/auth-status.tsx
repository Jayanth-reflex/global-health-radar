"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { createClient } from "@/lib/supabase/client";
import { isSupabaseConfigured } from "@/lib/supabase/env";

export function AuthStatus() {
  const router = useRouter();
  const [email, setEmail] = useState<string | null>(null);

  useEffect(() => {
    if (!isSupabaseConfigured) {
      return;
    }
    const supabase = createClient();
    supabase.auth.getUser().then(({ data }) => setEmail(data.user?.email ?? null));
    const { data } = supabase.auth.onAuthStateChange((_event, session) =>
      setEmail(session?.user?.email ?? null),
    );
    return () => data.subscription.unsubscribe();
  }, []);

  if (!isSupabaseConfigured) {
    return null;
  }

  if (!email) {
    return (
      <Link href="/login" className="hover:text-zinc-900 dark:hover:text-zinc-50">
        Sign in
      </Link>
    );
  }

  async function signOut() {
    await createClient().auth.signOut();
    setEmail(null);
    router.refresh();
  }

  return (
    <div className="flex items-center gap-2">
      <span className="hidden text-zinc-500 sm:inline">{email}</span>
      <button onClick={() => void signOut()} className="hover:text-zinc-900 dark:hover:text-zinc-50">
        Sign out
      </button>
    </div>
  );
}
