"use client";

import { apiFetch } from "@/lib/api";
import { getCurrentUser } from "@/lib/session";
import { AuthUser } from "@/lib/types";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";

export function SessionBar() {
  const router = useRouter();
  const pathname = usePathname();
  const [sessionUser, setSessionUser] = useState<AuthUser | null>(null);
  const [checking, setChecking] = useState(true);
  const [pending, setPending] = useState(false);

  useEffect(() => {
    let active = true;

    async function loadUser() {
      try {
        const currentUser = await getCurrentUser();
        if (active) {
          setSessionUser(currentUser);
        }
      } finally {
        if (active) {
          setChecking(false);
        }
      }
    }

    void loadUser();

    return () => {
      active = false;
    };
  }, [pathname]);

  async function handleLogout() {
    setPending(true);

    try {
      await apiFetch<string>("/api/auth/logout", { method: "POST" });
      setSessionUser(null);
      router.replace("/login");
      router.refresh();
    } finally {
      setPending(false);
    }
  }

  if (checking) {
    return <div className="sessionBar">세션 확인 중...</div>;
  }

  if (!sessionUser) {
    return (
      <div className="sessionBar">
        <div className="sessionMeta">
          <span className="sessionPill">Guest</span>
          <span>로그인하면 사용자 조회와 관리자 기능이 열립니다.</span>
        </div>
        <div className="inlineActions">
          <Link className="ghostButton" href="/login">
            로그인
          </Link>
          <Link className="button" href="/signup">
            회원가입
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="sessionBar">
      <div className="sessionMeta">
        <span className="sessionPill">{sessionUser.role}</span>
        <strong>{sessionUser.name}</strong>
        <span className="muted">{sessionUser.loginId}</span>
      </div>
      <div className="inlineActions">
        <Link className="ghostButton" href="/me">
          내 정보
        </Link>
        <button className="button" disabled={pending} onClick={handleLogout} type="button">
          {pending ? "로그아웃 중..." : "로그아웃"}
        </button>
      </div>
    </div>
  );
}
