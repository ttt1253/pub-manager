"use client";

import { useEffect, useState } from "react";
import { apiFetch, getErrorMessage } from "@/lib/api";
import { UsageRecord } from "@/lib/types";
import { formatAmount } from "@/lib/format";
import { useSessionGuard } from "@/hooks/useSessionGuard";

export default function UserUsagesPage() {
  const { checking } = useSessionGuard();
  const [yearMonth, setYearMonth] = useState("");
  const [records, setRecords] = useState<UsageRecord[] | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  async function loadRecords(filter: string) {
    setLoading(true);
    setError(null);

    try {
      const query = filter ? `?yearMonth=${encodeURIComponent(filter)}` : "";
      const response = await apiFetch<UsageRecord[]>(`/api/user/usages${query}`);
      setRecords(response);
    } catch (caughtError) {
      setError(getErrorMessage(caughtError, "사용량 조회 중 오류가 발생했습니다."));
      setRecords(null);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    if (!checking) {
      void loadRecords("");
    }
  }, [checking]);

  const totalUsage = records?.reduce((sum, item) => sum + Number(item.usageAmount), 0) ?? 0;

  return (
    <section className="card">
      <div className="eyebrow">User</div>
      <h1 className="title">내 사용량 조회</h1>
      <p className="muted">`GET /api/user/usages` 목록과 `yearMonth` 단건 조회를 확인하는 화면입니다.</p>

      <div className="filters">
        <div className="field">
          <label htmlFor="usage-yearMonth">조회 월</label>
          <input
            id="usage-yearMonth"
            onChange={(event) => setYearMonth(event.target.value)}
            placeholder="예: 2026-03"
            value={yearMonth}
          />
        </div>
      </div>

      <div className="tableActions">
        <div className="inlineActions">
          <button className="button" onClick={() => void loadRecords(yearMonth)} type="button">
            조회
          </button>
          <button className="ghostButton" onClick={() => {
            setYearMonth("");
            void loadRecords("");
          }} type="button">
            전체 다시 보기
          </button>
        </div>
        <span className="muted">총 {records?.length ?? 0}건</span>
      </div>

      {!loading && records && (
        <div className="kpiGrid">
          <div className="kpiCard">
            조회 건수
            <strong>{records.length}</strong>
          </div>
          <div className="kpiCard">
            총 사용량
            <strong>{formatAmount(String(totalUsage))}</strong>
          </div>
          <div className="kpiCard">
            마지막 기준 월
            <strong>{records[0]?.yearMonth ?? "-"}</strong>
          </div>
        </div>
      )}

      {loading && <div className="notice">사용량 목록을 불러오는 중입니다.</div>}
      {checking && <div className="notice">세션 확인 후 페이지를 불러오는 중입니다.</div>}
      {error && <div className="error">{error}</div>}
      {!loading && records?.length === 0 && <div className="emptyState">조회된 사용량이 없습니다.</div>}

      {records && records.length > 0 && (
        <div className="tableWrap">
          <table className="userTable">
            <thead>
              <tr>
                <th>usageId</th>
                <th>yearMonth</th>
                <th>usageAmount</th>
              </tr>
            </thead>
            <tbody>
              {records.map((record) => (
                <tr key={record.usageId}>
                  <td className="mono">{record.usageId}</td>
                  <td>{record.yearMonth}</td>
                  <td>{formatAmount(record.usageAmount)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
