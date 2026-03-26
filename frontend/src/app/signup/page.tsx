"use client";

import { FormEvent, useState } from "react";
import { apiFetch, getErrorMessage } from "@/lib/api";
import { AuthUser } from "@/lib/types";

export default function SignUpPage() {
  const [loginId, setLoginId] = useState("");
  const [password, setPassword] = useState("");
  const [name, setName] = useState("");
  const [result, setResult] = useState<AuthUser | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPending(true);
    setError(null);

    try {
      const user = await apiFetch<AuthUser>("/api/auth/signup", {
        method: "POST",
        body: JSON.stringify({ loginId, password, name }),
      });
      setResult(user);
    } catch (caughtError) {
      setError(getErrorMessage(caughtError, "회원가입 중 알 수 없는 오류가 발생했습니다."));
      setResult(null);
    } finally {
      setPending(false);
    }
  }

  return (
    <section className="grid">
      <article className="card">
        <div className="eyebrow">Auth</div>
        <h1 className="title">회원가입</h1>
        <p className="muted">현재 백엔드 정책상 공개 회원가입으로는 `USER` 권한만 생성됩니다.</p>
        <div className="notice">
          입력 기준: `loginId` 50자 이하, `password` 8자 이상, `name` 100자 이하
        </div>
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
          <div className="field">
            <label htmlFor="name">이름</label>
            <input id="name" value={name} onChange={(event) => setName(event.target.value)} required />
          </div>
          <div className="buttonRow">
            <button className="button" disabled={pending} type="submit">
              {pending ? "가입 중..." : "회원가입"}
            </button>
          </div>
        </form>
      </article>

      <article className="card">
        <div className="eyebrow">Result</div>
        <h2 className="title">생성 결과</h2>
        {!result && !error && <div className="notice">회원가입 성공 후 생성된 사용자 정보가 표시됩니다.</div>}
        {result && (
          <>
            <div className="success">회원가입이 완료되었습니다. 바로 로그인 페이지로 이동해 세션을 만들 수 있습니다.</div>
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
          </>
        )}
        {error && <div className="error">{error}</div>}
      </article>
    </section>
  );
}
