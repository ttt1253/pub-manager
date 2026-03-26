"use client";

import { useEffect, useState } from "react";
import { apiFetch, getErrorMessage } from "@/lib/api";
import { PaymentRecord } from "@/lib/types";
import { formatAmount, formatDateTime } from "@/lib/format";
import { useSessionGuard } from "@/hooks/useSessionGuard";

export default function UserPaymentsPage() {
  const { checking } = useSessionGuard();
  const [records, setRecords] = useState<PaymentRecord[] | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    async function loadRecords() {
      setLoading(true);
      setError(null);

      try {
        const response = await apiFetch<PaymentRecord[]>("/api/user/payments");
        setRecords(response);
      } catch (caughtError) {
        setError(getErrorMessage(caughtError, "납부 조회 중 오류가 발생했습니다."));
        setRecords(null);
      } finally {
        setLoading(false);
      }
    }

    if (!checking) {
      void loadRecords();
    }
  }, [checking]);

  const totalPaid = records?.reduce((sum, record) => sum + Number(record.paidAmount), 0) ?? 0;

  return (
    <section className="card">
      <div className="eyebrow">User</div>
      <h1 className="title">내 납부 조회</h1>
      <p className="muted">현재는 `청구 1건당 1회 완납` 정책이라 납부 목록도 완료 기록 중심으로 표시됩니다.</p>

      {!loading && records && (
        <div className="kpiGrid">
          <div className="kpiCard">
            납부 건수
            <strong>{records.length}</strong>
          </div>
          <div className="kpiCard">
            총 납부 금액
            <strong>{formatAmount(String(totalPaid))}</strong>
          </div>
          <div className="kpiCard">
            마지막 결제수단
            <strong>{records[0]?.paymentMethod ?? "-"}</strong>
          </div>
        </div>
      )}

      {loading && <div className="notice">납부 목록을 불러오는 중입니다.</div>}
      {checking && <div className="notice">세션 확인 후 페이지를 불러오는 중입니다.</div>}
      {error && <div className="error">{error}</div>}
      {!loading && records?.length === 0 && <div className="emptyState">조회된 납부 내역이 없습니다.</div>}

      {records && records.length > 0 && (
        <div className="tableWrap">
          <table className="userTable">
            <thead>
              <tr>
                <th>paymentId</th>
                <th>billingId</th>
                <th>paidAmount</th>
                <th>paymentMethod</th>
                <th>paymentStatus</th>
                <th>paidAt</th>
              </tr>
            </thead>
            <tbody>
              {records.map((record) => (
                <tr key={record.paymentId}>
                  <td className="mono">{record.paymentId}</td>
                  <td className="mono">{record.billingId}</td>
                  <td>{formatAmount(record.paidAmount)}</td>
                  <td>{record.paymentMethod}</td>
                  <td>
                    <span className="statusPill">{record.paymentStatus}</span>
                  </td>
                  <td>{formatDateTime(record.paidAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
