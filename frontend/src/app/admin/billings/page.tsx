"use client";

import { useEffect, useState } from "react";
import { apiFetch, getErrorMessage } from "@/lib/api";
import { BillingRecord, BillingStatus, PageResponse } from "@/lib/types";
import { formatAmount, formatDateTime } from "@/lib/format";
import { AdminPageGuard } from "@/components/AdminPageGuard";
import { FeedbackStack } from "@/components/FeedbackStack";
import { PageNavigator } from "@/components/PageNavigator";
import { FormSection } from "@/components/FormSection";
import { isPositiveInteger, isValidYearMonth } from "@/lib/validation";

const statusOptions: Array<BillingStatus | ""> = ["", "BILLED", "PAID"];

export default function AdminBillingsPage() {
  const [pageData, setPageData] = useState<PageResponse<BillingRecord> | null>(null);
  const [userId, setUserId] = useState("");
  const [yearMonth, setYearMonth] = useState("");
  const [status, setStatus] = useState<BillingStatus | "">("");
  const [createUserId, setCreateUserId] = useState("");
  const [createYearMonth, setCreateYearMonth] = useState("");
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const createBillingValid = isPositiveInteger(createUserId) && isValidYearMonth(createYearMonth);

  async function loadRecords(targetPage = page) {
    setLoading(true);
    setError(null);
    setMessage(null);

    try {
      const params = new URLSearchParams({ page: String(targetPage), size: "10" });
      if (userId.trim()) {
        params.set("userId", userId.trim());
      }
      if (yearMonth.trim()) {
        params.set("yearMonth", yearMonth.trim());
      }
      if (status) {
        params.set("status", status);
      }

      const response = await apiFetch<PageResponse<BillingRecord>>(`/api/admin/billings?${params.toString()}`);
      setPage(targetPage);
      setPageData(response);
    } catch (caughtError) {
      setError(getErrorMessage(caughtError, "관리자 청구 조회 중 오류가 발생했습니다."));
      setPageData(null);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadRecords(0);
  }, []);

  return (
    <AdminPageGuard>
      <section className="card">
        <div className="eyebrow">Admin</div>
        <h1 className="title">청구 목록</h1>
        <p className="muted">관리자 청구 필터와 페이징 응답을 그대로 확인하는 화면입니다.</p>

        <div className="sectionSplit">
        <FormSection eyebrow="Create Billing" hint="사용량과 정책이 준비된 사용자/월이어야 실제 생성됩니다.">
          <div className="form">
            <div className="field">
              <label htmlFor="create-billing-userId">userId</label>
              <input id="create-billing-userId" value={createUserId} onChange={(event) => setCreateUserId(event.target.value)} />
              {!isPositiveInteger(createUserId) && createUserId && <small>양의 정수 userId가 필요합니다.</small>}
            </div>
            <div className="field">
              <label htmlFor="create-billing-yearMonth">yearMonth</label>
              <input id="create-billing-yearMonth" placeholder="예: 2026-03" value={createYearMonth} onChange={(event) => setCreateYearMonth(event.target.value)} />
              {!isValidYearMonth(createYearMonth) && createYearMonth && <small>`yyyy-MM` 형식이어야 합니다.</small>}
            </div>
            <div className="buttonRow">
              <button
                className="button"
                disabled={!createBillingValid}
                onClick={async () => {
                  setError(null);
                  setMessage(null);
                  try {
                    const created = await apiFetch<BillingRecord>("/api/admin/billings/manual", {
                      method: "POST",
                      body: JSON.stringify({
                        userId: Number(createUserId),
                        yearMonth: createYearMonth,
                      }),
                    });
                    setMessage(`청구 ${created.billingId} 번이 생성되었습니다.`);
                    setUserId(String(created.userId));
                    setYearMonth(created.yearMonth);
                    await loadRecords(0);
                  } catch (caughtError) {
                    setError(getErrorMessage(caughtError, "청구 생성 중 오류가 발생했습니다."));
                  }
                }}
                type="button"
              >
                수동 청구 생성
              </button>
            </div>
          </div>
        </FormSection>
        </div>

      <div className="filters">
        <div className="field">
          <label htmlFor="billing-userId">userId</label>
          <input id="billing-userId" value={userId} onChange={(event) => setUserId(event.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="billing-yearMonth">yearMonth</label>
          <input id="billing-yearMonth" placeholder="예: 2026-03" value={yearMonth} onChange={(event) => setYearMonth(event.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="billing-status">status</label>
          <select id="billing-status" value={status} onChange={(event) => setStatus(event.target.value as BillingStatus | "")}>
            {statusOptions.map((option) => (
              <option key={option || "ALL"} value={option}>
                {option || "ALL"}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div className="tableActions">
        <div className="inlineActions">
          <button className="button" onClick={() => void loadRecords(0)} type="button">조회</button>
          <button className="ghostButton" onClick={() => {
            setUserId("");
            setYearMonth("");
            setStatus("");
            void loadRecords(0);
          }} type="button">필터 초기화</button>
        </div>
        <span className="muted">총 {pageData?.totalElements ?? 0}건</span>
      </div>

        <FeedbackStack
          emptyMessage="조건에 맞는 청구가 없습니다."
          errorMessage={error}
          loadingMessage={loading ? "청구 목록을 불러오는 중입니다." : null}
          showEmpty={!loading && !!pageData && pageData.content.length === 0}
          successMessage={message}
        />

        {pageData && pageData.content.length > 0 && (
          <>
            <div className="tableWrap">
              <table className="userTable">
                <thead>
                  <tr>
                    <th>billingId</th>
                    <th>userId</th>
                    <th>policyId</th>
                    <th>yearMonth</th>
                    <th>totalAmount</th>
                    <th>status</th>
                    <th>billedAt</th>
                  </tr>
                </thead>
                <tbody>
                  {pageData.content.map((record) => (
                    <tr key={record.billingId}>
                      <td className="mono">{record.billingId}</td>
                      <td className="mono">{record.userId}</td>
                      <td className="mono">{record.policyId}</td>
                      <td>{record.yearMonth}</td>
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

            <PageNavigator
              currentPage={pageData.number}
              first={pageData.first}
              last={pageData.last}
              onNext={() => void loadRecords(page + 1)}
              onPrevious={() => void loadRecords(page - 1)}
              totalPages={pageData.totalPages}
            />
          </>
        )}
      </section>
    </AdminPageGuard>
  );
}
