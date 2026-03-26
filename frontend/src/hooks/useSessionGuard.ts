"use client";

import { getCurrentUser } from "@/lib/session";
import { AuthUser, UserRole } from "@/lib/types";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";

interface UseSessionGuardOptions {
  requiredRole?: UserRole;
}

interface UseSessionGuardResult {
  sessionUser: AuthUser | null;
  checking: boolean;
}

export function useSessionGuard(options?: UseSessionGuardOptions): UseSessionGuardResult {
  const router = useRouter();
  const pathname = usePathname();
  const [sessionUser, setSessionUser] = useState<AuthUser | null>(null);
  const [checking, setChecking] = useState(true);

  useEffect(() => {
    let active = true;

    async function loadSession() {
      try {
        const currentUser = await getCurrentUser();

        if (!active) {
          return;
        }

        if (!currentUser) {
          router.replace(`/login?redirect=${encodeURIComponent(pathname)}`);
          setSessionUser(null);
          setChecking(false);
          return;
        }

        if (options?.requiredRole && currentUser.role !== options.requiredRole) {
          router.replace("/me?forbidden=1");
          setSessionUser(currentUser);
          setChecking(false);
          return;
        }

        setSessionUser(currentUser);
        setChecking(false);
      } catch {
        if (!active) {
          return;
        }

        router.replace(`/login?redirect=${encodeURIComponent(pathname)}`);
        setSessionUser(null);
        setChecking(false);
      }
    }

    void loadSession();

    return () => {
      active = false;
    };
  }, [options?.requiredRole, pathname, router]);

  return { sessionUser, checking };
}
