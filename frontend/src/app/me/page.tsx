"use client";

import { useEffect, useState } from "react";
import { apiFetch, getErrorMessage } from "@/lib/api";
import { useSessionGuard } from "@/hooks/useSessionGuard";

export default function MePage() {
  const { sessionUser, checking } = useSessionGuard();
  const [error, setError] = useState<string | null>(null);
  const [logoutMessage, setLogoutMessage] = useState<string | null>(null);
  const [pending, setPending] = useState(false);
  const [forbidden, setForbidden] = useState(false);

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    setForbidden(params.get("forbidden") === "1");
  }, []);

  async function handleLogout() {
    setPending(true);
    setError(null);
    setLogoutMessage(null);

    try {
      const message = await apiFetch<string>("/api/auth/logout", {
        method: "POST",
      });
      setLogoutMessage(message);
    } catch (caughtError) {
      setError(getErrorMessage(caughtError, "로그아웃 중 오류가 발생했습니다."));
    } finally {
      setPending(false);
    }
  }

  return (
    <section className="grid">
      <article className="card">
        <div className="eyebrow">Session</div>
        <h1 className="title">내 정보</h1>
        <p className="muted">`GET /api/user/me` 응답을 그대로 보여주는 테스트 페이지입니다.</p>
        <div className="buttonRow">
          <button className="ghostButton" disabled={pending} onClick={() => window.location.reload()} type="button">
            다시 조회
          </button>
          <button className="button" disabled={pending} onClick={handleLogout} type="button">
            {pending ? "처리 중..." : "로그아웃"}
          </button>
        </div>
      </article>

      <article className="card">
        <div className="eyebrow">Profile</div>
        <h2 className="title">현재 세션 상태</h2>
        {checking && <div className="notice">세션을 확인하는 중입니다.</div>}
        {forbidden && (
          <div className="error">관리자 전용 페이지에 접근하려고 했습니다. 현재 권한으로 가능한 화면만 사용하세요.</div>
        )}
        {sessionUser && (
          <div className="detailList">
            <div className="detailItem">
              <span>userId</span>
              <strong>{sessionUser.userId}</strong>
            </div>
            <div className="detailItem">
              <span>loginId</span>
              <strong>{sessionUser.loginId}</strong>
            </div>
            <div className="detailItem">
              <span>name</span>
              <strong>{sessionUser.name}</strong>
            </div>
            <div className="detailItem">
              <span>role</span>
              <strong>{sessionUser.role}</strong>
            </div>
          </div>
        )}
        {logoutMessage && <div className="success">{logoutMessage}</div>}
        {error && <div className="error">{error}</div>}
      </article>
    </section>
  );
}
