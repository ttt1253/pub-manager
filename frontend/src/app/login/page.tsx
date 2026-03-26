"use client";

import { FormEvent, useState } from "react";
import { apiFetch, getErrorMessage } from "@/lib/api";
import { AuthUser } from "@/lib/types";
import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { getCurrentUser } from "@/lib/session";

export default function LoginPage() {
  const router = useRouter();
  const [loginId, setLoginId] = useState("");
  const [password, setPassword] = useState("");
  const [result, setResult] = useState<AuthUser | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);
  const [redirectTo, setRedirectTo] = useState("/");

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    setRedirectTo(params.get("redirect") || "/");
  }, []);

  useEffect(() => {
    async function checkSession() {
      const currentUser = await getCurrentUser();
      if (currentUser) {
        router.replace(redirectTo);
      }
    }

    void checkSession();
  }, [redirectTo, router]);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPending(true);
    setError(null);

    try {
      const user = await apiFetch<AuthUser>("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ loginId, password }),
      });
      setResult(user);
      router.replace(redirectTo);
      router.refresh();
    } catch (caughtError) {
      setError(getErrorMessage(caughtError, "로그인 중 알 수 없는 오류가 발생했습니다."));
      setResult(null);
    } finally {
      setPending(false);
    }
  }

  return (
    <section className="grid">
      <article className="card">
        <div className="eyebrow">Auth</div>
        <h1 className="title">로그인</h1>
        <p className="muted">세션 쿠키가 발급되면 이후 `/me` 와 보호 페이지가 같은 브라우저에서 동작합니다.</p>
        <div className="notice">로그인이 안 되면 아이디/비밀번호 또는 계정 상태를 먼저 확인하세요.</div>
        <form className="form" onSubmit={handleSubmit}>
          <div className="field">
            <label htmlFor="loginId">아이디</label>
            <input id="loginId" value={loginId} onChange={(event) => setLoginId(event.target.value)} required />
          </div>
          <div className="field">
            <label htmlFor="password">비밀번호</label>
            <input
              id="password"
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              required
            />
          </div>
          <div className="buttonRow">
            <button className="button" disabled={pending} type="submit">
              {pending ? "로그인 중..." : "로그인"}
            </button>
          </div>
        </form>
      </article>

      <article className="card">
        <div className="eyebrow">Result</div>
        <h2 className="title">응답 확인</h2>
        <div className="notice">로그인 성공 후에는 원래 가려던 보호 페이지로 자동 이동합니다.</div>
        {!result && !error && <div className="notice">로그인 성공 시 사용자 정보가 여기 표시됩니다.</div>}
        {result && (
          <div className="detailList">
            <div className="detailItem">
              <span>userId</span>
              <strong>{result.userId}</strong>
            </div>
            <div className="detailItem">
              <span>loginId</span>
              <strong>{result.loginId}</strong>
            </div>
            <div className="detailItem">
              <span>name</span>
              <strong>{result.name}</strong>
            </div>
            <div className="detailItem">
              <span>role</span>
              <strong>{result.role}</strong>
            </div>
          </div>
        )}
        {error && <div className="error">{error}</div>}
      </article>
    </section>
  );
}
