"use client";

import { useEffect, useState } from "react";
import { apiFetch, getErrorMessage } from "@/lib/api";
import { BillingRecord } from "@/lib/types";
import { formatAmount, formatDateTime } from "@/lib/format";
import { useSessionGuard } from "@/hooks/useSessionGuard";

export default function UserBillingsPage() {
  const { checking } = useSessionGuard();
  const [records, setRecords] = useState<BillingRecord[] | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    async function loadRecords() {
      setLoading(true);
      setError(null);

      try {
        const response = await apiFetch<BillingRecord[]>("/api/user/billings");
        setRecords(response);
      } catch (caughtError) {
        setError(getErrorMessage(caughtError, "청구 조회 중 오류가 발생했습니다."));
        setRecords(null);
      } finally {
        setLoading(false);
      }
    }

    if (!checking) {
      void loadRecords();
    }
  }, [checking]);

  const unpaidCount = records?.filter((record) => record.status === "BILLED").length ?? 0;
  const totalAmount = records?.reduce((sum, record) => sum + Number(record.totalAmount), 0) ?? 0;

  return (
    <section className="card">
      <div className="eyebrow">User</div>
      <h1 className="title">내 청구 조회</h1>
      <p className="muted">현재 로그인 사용자의 청구 목록을 최신 월 순으로 보여줍니다.</p>

      {!loading && records && (
        <div className="kpiGrid">
          <div className="kpiCard">
            청구 건수
            <strong>{records.length}</strong>
          </div>
          <div className="kpiCard">
            미납 건수
            <strong>{unpaidCount}</strong>
          </div>
          <div className="kpiCard">
            총 청구 금액
            <strong>{formatAmount(String(totalAmount))}</strong>
          </div>
        </div>
      )}

      {loading && <div className="notice">청구 목록을 불러오는 중입니다.</div>}
      {checking && <div className="notice">세션 확인 후 페이지를 불러오는 중입니다.</div>}
      {error && <div className="error">{error}</div>}
      {!loading && records?.length === 0 && <div className="emptyState">조회된 청구가 없습니다.</div>}

      {records && records.length > 0 && (
        <div className="tableWrap">
          <table className="userTable">
            <thead>
              <tr>
                <th>billingId</th>
                <th>yearMonth</th>
                <th>policyId</th>
                <th>totalAmount</th>
                <th>status</th>
                <th>billedAt</th>
              </tr>
            </thead>
            <tbody>
              {records.map((record) => (
                <tr key={record.billingId}>
                  <td className="mono">{record.billingId}</td>
                  <td>{record.yearMonth}</td>
                  <td className="mono">{record.policyId}</td>
                  <td>{formatAmount(record.totalAmount)}</td>
                  <td>
                    <span className={`statusPill ${record.status === "PAID" ? "" : "inactive"}`}>{record.status}</span>
                  </td>
                  <td>{formatDateTime(record.billedAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
