"use client";

import { useEffect, useState } from "react";
import { apiFetch, getErrorMessage } from "@/lib/api";
import { PageResponse, PaymentRecord } from "@/lib/types";
import { formatAmount, formatDateTime } from "@/lib/format";
import { AdminPageGuard } from "@/components/AdminPageGuard";
import { FeedbackStack } from "@/components/FeedbackStack";
import { PageNavigator } from "@/components/PageNavigator";
import { FormSection } from "@/components/FormSection";
import { isPositiveInteger, isPositiveNumber } from "@/lib/validation";

export default function AdminPaymentsPage() {
  const [pageData, setPageData] = useState<PageResponse<PaymentRecord> | null>(null);
  const [userId, setUserId] = useState("");
  const [billingId, setBillingId] = useState("");
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [createBillingId, setCreateBillingId] = useState("");
  const [paidAmount, setPaidAmount] = useState("");
  const [paymentMethod, setPaymentMethod] = useState("CARD");
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const createPaymentValid = isPositiveInteger(createBillingId) && isPositiveNumber(paidAmount);

  async function loadRecords(targetPage = page) {
    setLoading(true);
    setError(null);
    setMessage(null);

    try {
      const params = new URLSearchParams({ page: String(targetPage), size: "10" });
      if (userId.trim()) {
        params.set("userId", userId.trim());
      }
      if (billingId.trim()) {
        params.set("billingId", billingId.trim());
      }
      if (startDate.trim()) {
        params.set("startDate", startDate.trim());
      }
      if (endDate.trim()) {
        params.set("endDate", endDate.trim());
      }

      const response = await apiFetch<PageResponse<PaymentRecord>>(`/api/admin/payments?${params.toString()}`);
      setPage(targetPage);
      setPageData(response);
    } catch (caughtError) {
      setError(getErrorMessage(caughtError, "관리자 납부 조회 중 오류가 발생했습니다."));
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
        <h1 className="title">납부 목록</h1>
        <p className="muted">관리자 납부 필터와 페이징 응답을 그대로 확인하는 화면입니다.</p>

        <div className="sectionSplit">
        <FormSection eyebrow="Create Payment" hint="청구 금액과 같은 금액을 넣어야 백엔드 검증을 통과합니다.">
          <div className="form">
            <div className="field">
              <label htmlFor="create-payment-billingId">billingId</label>
              <input id="create-payment-billingId" value={createBillingId} onChange={(event) => setCreateBillingId(event.target.value)} />
              {!isPositiveInteger(createBillingId) && createBillingId && <small>양의 정수 billingId가 필요합니다.</small>}
            </div>
            <div className="field">
              <label htmlFor="create-payment-amount">paidAmount</label>
              <input id="create-payment-amount" value={paidAmount} onChange={(event) => setPaidAmount(event.target.value)} />
              {!isPositiveNumber(paidAmount) && paidAmount && <small>0보다 큰 숫자여야 합니다.</small>}
            </div>
            <div className="field">
              <label htmlFor="create-payment-method">paymentMethod</label>
              <select id="create-payment-method" value={paymentMethod} onChange={(event) => setPaymentMethod(event.target.value)}>
                <option value="CARD">CARD</option>
                <option value="BANK">BANK</option>
                <option value="CASH">CASH</option>
              </select>
            </div>
            <div className="buttonRow">
              <button
                className="button"
                disabled={!createPaymentValid}
                onClick={async () => {
                  setError(null);
                  setMessage(null);
                  try {
                    const created = await apiFetch<PaymentRecord>("/api/admin/payments", {
                      method: "POST",
                      body: JSON.stringify({
                        billingId: Number(createBillingId),
                        paidAmount,
                        paymentMethod,
                      }),
                    });
                    setMessage(`납부 ${created.paymentId} 번이 생성되었습니다.`);
                    setBillingId(String(created.billingId));
                    await loadRecords(0);
                  } catch (caughtError) {
                    setError(getErrorMessage(caughtError, "관리자 납부 등록 중 오류가 발생했습니다."));
                  }
                }}
                type="button"
              >
                관리자 대납 등록
              </button>
            </div>
          </div>
        </FormSection>
        </div>

      <div className="filters">
        <div className="field">
          <label htmlFor="payment-userId">userId</label>
          <input id="payment-userId" value={userId} onChange={(event) => setUserId(event.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="payment-billingId">billingId</label>
          <input id="payment-billingId" value={billingId} onChange={(event) => setBillingId(event.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="payment-startDate">startDate</label>
          <input id="payment-startDate" type="date" value={startDate} onChange={(event) => setStartDate(event.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="payment-endDate">endDate</label>
          <input id="payment-endDate" type="date" value={endDate} onChange={(event) => setEndDate(event.target.value)} />
        </div>
      </div>

      <div className="tableActions">
        <div className="inlineActions">
          <button className="button" onClick={() => void loadRecords(0)} type="button">조회</button>
          <button className="ghostButton" onClick={() => {
            setUserId("");
            setBillingId("");
            setStartDate("");
            setEndDate("");
            void loadRecords(0);
          }} type="button">필터 초기화</button>
        </div>
        <span className="muted">총 {pageData?.totalElements ?? 0}건</span>
      </div>

        <FeedbackStack
          emptyMessage="조건에 맞는 납부 내역이 없습니다."
          errorMessage={error}
          loadingMessage={loading ? "납부 목록을 불러오는 중입니다." : null}
          showEmpty={!loading && !!pageData && pageData.content.length === 0}
          successMessage={message}
        />

        {pageData && pageData.content.length > 0 && (
          <>
            <div className="tableWrap">
              <table className="userTable">
                <thead>
                  <tr>
                    <th>paymentId</th>
                    <th>billingId</th>
                    <th>userId</th>
                    <th>paidAmount</th>
                    <th>paymentMethod</th>
                    <th>paymentStatus</th>
                    <th>paidAt</th>
                  </tr>
                </thead>
                <tbody>
                  {pageData.content.map((record) => (
                    <tr key={record.paymentId}>
                      <td className="mono">{record.paymentId}</td>
                      <td className="mono">{record.billingId}</td>
                      <td className="mono">{record.userId}</td>
                      <td>{formatAmount(record.paidAmount)}</td>
                      <td>{record.paymentMethod}</td>
                      <td><span className="statusPill">{record.paymentStatus}</span></td>
                      <td>{formatDateTime(record.paidAt)}</td>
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
