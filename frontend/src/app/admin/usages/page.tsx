"use client";

import { useEffect, useState } from "react";
import { apiFetch, getErrorMessage } from "@/lib/api";
import { UsageRecord } from "@/lib/types";
import { formatAmount } from "@/lib/format";
import { AdminPageGuard } from "@/components/AdminPageGuard";
import { FeedbackStack } from "@/components/FeedbackStack";
import { FormSection } from "@/components/FormSection";
import { isPositiveInteger, isPositiveNumber, isValidYearMonth } from "@/lib/validation";

export default function AdminUsagesPage() {
  const [records, setRecords] = useState<UsageRecord[] | null>(null);
  const [userId, setUserId] = useState("");
  const [yearMonth, setYearMonth] = useState("");
  const [createUserId, setCreateUserId] = useState("");
  const [createYearMonth, setCreateYearMonth] = useState("");
  const [createUsageAmount, setCreateUsageAmount] = useState("");
  const [updateUsageId, setUpdateUsageId] = useState("");
  const [updateUsageAmount, setUpdateUsageAmount] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const createUsageValid =
    isPositiveInteger(createUserId) &&
    isValidYearMonth(createYearMonth) &&
    isPositiveNumber(createUsageAmount);
  const updateUsageValid =
    isPositiveInteger(updateUsageId) &&
    isPositiveNumber(updateUsageAmount);

  async function loadRecords() {
    setLoading(true);
    setError(null);
    setMessage(null);

    try {
      const params = new URLSearchParams();
      if (userId.trim()) {
        params.set("userId", userId.trim());
      }
      if (yearMonth.trim()) {
        params.set("yearMonth", yearMonth.trim());
      }

      const query = params.toString() ? `?${params.toString()}` : "";
      const response = await apiFetch<UsageRecord[]>(`/api/admin/usages${query}`);
      setRecords(response);
    } catch (caughtError) {
      setError(getErrorMessage(caughtError, "관리자 사용량 조회 중 오류가 발생했습니다."));
      setRecords(null);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadRecords();
  }, []);

  return (
    <AdminPageGuard>
      <section className="card">
        <div className="eyebrow">Admin</div>
        <h1 className="title">사용량 목록</h1>
        <p className="muted">`userId`, `yearMonth` 조건 조회를 그대로 테스트하는 화면입니다.</p>

        <div className="sectionSplit">
        <FormSection eyebrow="Create Usage" hint="사용자 ID, 대상 월, 사용량 형식이 맞아야 제출할 수 있습니다.">
          <div className="form">
            <div className="field">
              <label htmlFor="create-usage-userId">userId</label>
              <input id="create-usage-userId" value={createUserId} onChange={(event) => setCreateUserId(event.target.value)} />
              {!isPositiveInteger(createUserId) && createUserId && <small>양의 정수 userId가 필요합니다.</small>}
            </div>
            <div className="field">
              <label htmlFor="create-usage-yearMonth">yearMonth</label>
              <input id="create-usage-yearMonth" placeholder="예: 2026-03" value={createYearMonth} onChange={(event) => setCreateYearMonth(event.target.value)} />
              {!isValidYearMonth(createYearMonth) && createYearMonth && <small>`yyyy-MM` 형식이어야 합니다.</small>}
            </div>
            <div className="field">
              <label htmlFor="create-usage-amount">usageAmount</label>
              <input id="create-usage-amount" placeholder="예: 20.75" value={createUsageAmount} onChange={(event) => setCreateUsageAmount(event.target.value)} />
              {!isPositiveNumber(createUsageAmount) && createUsageAmount && <small>0보다 큰 숫자여야 합니다.</small>}
            </div>
            <div className="buttonRow">
              <button
                className="button"
                disabled={!createUsageValid}
                onClick={async () => {
                  setError(null);
                  setMessage(null);
                  try {
                    const created = await apiFetch<UsageRecord>("/api/admin/usages", {
                      method: "POST",
                      body: JSON.stringify({
                        userId: Number(createUserId),
                        yearMonth: createYearMonth,
                        usageAmount: createUsageAmount,
                      }),
                    });
                    setMessage(`사용량 ${created.usageId} 번이 생성되었습니다.`);
                    setUserId(String(created.userId));
                    setYearMonth(created.yearMonth);
                    await loadRecords();
                  } catch (caughtError) {
                    setError(getErrorMessage(caughtError, "사용량 생성 중 오류가 발생했습니다."));
                  }
                }}
                type="button"
              >
                사용량 등록
              </button>
            </div>
          </div>
        </FormSection>

        <FormSection eyebrow="Update Usage" hint="이미 생성된 usageId와 수정할 사용량을 넣습니다.">
          <div className="form">
            <div className="field">
              <label htmlFor="update-usage-id">usageId</label>
              <input id="update-usage-id" value={updateUsageId} onChange={(event) => setUpdateUsageId(event.target.value)} />
              {!isPositiveInteger(updateUsageId) && updateUsageId && <small>양의 정수 usageId가 필요합니다.</small>}
            </div>
            <div className="field">
              <label htmlFor="update-usage-amount">usageAmount</label>
              <input id="update-usage-amount" placeholder="예: 32.10" value={updateUsageAmount} onChange={(event) => setUpdateUsageAmount(event.target.value)} />
              {!isPositiveNumber(updateUsageAmount) && updateUsageAmount && <small>0보다 큰 숫자여야 합니다.</small>}
            </div>
            <div className="buttonRow">
              <button
                className="ghostButton"
                disabled={!updateUsageValid}
                onClick={async () => {
                  setError(null);
                  setMessage(null);
                  try {
                    const updated = await apiFetch<UsageRecord>(`/api/admin/usages/${updateUsageId}`, {
                      method: "PATCH",
                      body: JSON.stringify({
                        usageAmount: updateUsageAmount,
                      }),
                    });
                    setMessage(`사용량 ${updated.usageId} 번이 수정되었습니다.`);
                    await loadRecords();
                  } catch (caughtError) {
                    setError(getErrorMessage(caughtError, "사용량 수정 중 오류가 발생했습니다."));
                  }
                }}
                type="button"
              >
                사용량 수정
              </button>
            </div>
          </div>
        </FormSection>
        </div>

      <div className="filters">
        <div className="field">
          <label htmlFor="admin-usage-userId">userId</label>
          <input id="admin-usage-userId" value={userId} onChange={(event) => setUserId(event.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="admin-usage-yearMonth">yearMonth</label>
          <input id="admin-usage-yearMonth" placeholder="예: 2026-03" value={yearMonth} onChange={(event) => setYearMonth(event.target.value)} />
        </div>
      </div>

      <div className="tableActions">
        <div className="inlineActions">
          <button className="button" onClick={() => void loadRecords()} type="button">조회</button>
          <button className="ghostButton" onClick={() => {
            setUserId("");
            setYearMonth("");
            void loadRecords();
          }} type="button">필터 초기화</button>
        </div>
        <span className="muted">총 {records?.length ?? 0}건</span>
      </div>

        <FeedbackStack
          emptyMessage="조건에 맞는 사용량이 없습니다."
          errorMessage={error}
          loadingMessage={loading ? "사용량 목록을 불러오는 중입니다." : null}
          showEmpty={!loading && (records?.length ?? 0) === 0}
          successMessage={message}
        />

        {records && records.length > 0 && (
          <div className="tableWrap">
            <table className="userTable">
              <thead>
                <tr>
                  <th>usageId</th>
                  <th>userId</th>
                  <th>yearMonth</th>
                  <th>usageAmount</th>
                </tr>
              </thead>
              <tbody>
                {records.map((record) => (
                  <tr key={record.usageId}>
                    <td className="mono">{record.usageId}</td>
                    <td className="mono">{record.userId}</td>
                    <td>{record.yearMonth}</td>
                    <td>{formatAmount(record.usageAmount)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </AdminPageGuard>
  );
}
