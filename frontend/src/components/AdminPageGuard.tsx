"use client";

import { ReactNode } from "react";
import { useSessionGuard } from "@/hooks/useSessionGuard";

export function AdminPageGuard({ children }: { children: ReactNode }) {
  const { sessionUser, checking } = useSessionGuard({ requiredRole: "ADMIN" });

  if (checking || !sessionUser || sessionUser.role !== "ADMIN") {
    return (
      <section className="card">
        <div className="notice">관리자 권한과 세션을 확인하는 중입니다.</div>
      </section>
    );
  }

  return <>{children}</>;
}
