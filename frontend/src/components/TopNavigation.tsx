"use client";

import { getCurrentUser } from "@/lib/session";
import { AuthUser } from "@/lib/types";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useState } from "react";

export function TopNavigation() {
  const pathname = usePathname();
  const [sessionUser, setSessionUser] = useState<AuthUser | null>(null);

  useEffect(() => {
    let active = true;

    async function loadUser() {
      try {
        const currentUser = await getCurrentUser();
        if (active) {
          setSessionUser(currentUser);
        }
      } catch {
        if (active) {
          setSessionUser(null);
        }
      }
    }

    void loadUser();

    return () => {
      active = false;
    };
  }, [pathname]);

  return (
    <div className="nav">
      {sessionUser?.role === "USER" && (
        <div className="navSection">
          <div className="navSectionTitle">User</div>
          <div className="navLinks">
            <Link href="/me">내 정보</Link>
            <Link href="/user/usages">내 사용량</Link>
            <Link href="/user/billings">내 청구</Link>
            <Link href="/user/payments">내 납부</Link>
          </div>
        </div>
      )}
      {sessionUser?.role === "ADMIN" && (
        <div className="navSection adminSection">
          <div className="navSectionTitle">Admin</div>
          <div className="navLinks">
            <Link href="/me">내 정보</Link>
            <Link href="/admin/users">관리자 사용자</Link>
            <Link href="/admin/usages">관리자 사용량</Link>
            <Link href="/admin/policies">관리자 정책</Link>
            <Link href="/admin/billings">관리자 청구</Link>
            <Link href="/admin/payments">관리자 납부</Link>
            <Link href="/admin/batch">관리자 배치</Link>
          </div>
        </div>
      )}
    </div>
  );
}
