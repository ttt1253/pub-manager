"use client";

import { apiFetch, getErrorMessage } from "@/lib/api";
import { BatchExecutionRecord } from "@/lib/types";
import { useState } from "react";
import { AdminPageGuard } from "@/components/AdminPageGuard";
import { FeedbackStack } from "@/components/FeedbackStack";
import { isValidYearMonth } from "@/lib/validation";

export default function AdminBatchPage() {
  const [yearMonth, setYearMonth] = useState("");
  const [result, setResult] = useState<BatchExecutionRecord | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function handleRunBatch() {
    setPending(true);
    setError(null);
    setResult(null);

    try {
      const response = await apiFetch<BatchExecutionRecord>("/api/admin/batch/billings", {
        method: "POST",
        body: JSON.stringify({ yearMonth }),
      });
      setResult(response);
    } catch (caughtError) {
      setError(getErrorMessage(caughtError, "배치 실행 중 오류가 발생했습니다."));
    } finally {
      setPending(false);
    }
  }

  return (
    <AdminPageGuard>
      <section className="grid">
        <article className="card">
          <div className="eyebrow">Admin Batch</div>
          <h1 className="title">월별 청구 배치 실행</h1>
          <p className="muted">
            현재 백엔드는 `yearMonth` 하나를 받아 해당 월 사용량 기준으로 청구 배치를 실행합니다.
            중복 실행해도 기존 청구는 다시 만들지 않습니다.
          </p>

          <div className="form">
            <div className="field">
              <label htmlFor="batch-yearMonth">yearMonth</label>
              <input
                id="batch-yearMonth"
                placeholder="예: 2026-09"
                value={yearMonth}
                onChange={(event) => setYearMonth(event.target.value)}
              />
              {!isValidYearMonth(yearMonth) && yearMonth && <small>`yyyy-MM` 형식이어야 합니다.</small>}
            </div>
            <div className="buttonRow">
              <button className="button" disabled={pending || !isValidYearMonth(yearMonth)} onClick={() => void handleRunBatch()} type="button">
                {pending ? "실행 중..." : "배치 실행"}
              </button>
            </div>
          </div>
        </article>

        <article className="card">
          <div className="eyebrow">Execution Result</div>
          <h2 className="title">실행 결과</h2>
          <FeedbackStack
            errorMessage={error}
            loadingMessage={pending ? "배치를 실행하는 중입니다." : null}
          />
          {!result && !error && !pending && (
            <div className="notice">
              배치 실행 후 `jobExecutionId`, `jobName`, `status`, `yearMonth` 응답이 표시됩니다.
            </div>
          )}
          {result && (
            <div className="detailList">
              <div className="detailItem">
                <span>jobExecutionId</span>
                <strong>{result.jobExecutionId}</strong>
              </div>
              <div className="detailItem">
                <span>jobName</span>
                <strong>{result.jobName}</strong>
              </div>
              <div className="detailItem">
                <span>status</span>
                <strong>{result.status}</strong>
              </div>
              <div className="detailItem">
                <span>yearMonth</span>
                <strong>{result.yearMonth}</strong>
              </div>
            </div>
          )}
        </article>
      </section>
    </AdminPageGuard>
  );
}
