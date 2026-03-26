"use client";

import { useEffect, useState } from "react";
import { apiFetch, getErrorMessage } from "@/lib/api";
import { PolicyRecord } from "@/lib/types";
import { formatAmount, formatDate } from "@/lib/format";
import { AdminPageGuard } from "@/components/AdminPageGuard";
import { FeedbackStack } from "@/components/FeedbackStack";
import { FormSection } from "@/components/FormSection";
import { hasDateValue, isNonNegativeNumber, isPositiveInteger, isValidYearMonth } from "@/lib/validation";

export default function AdminPoliciesPage() {
  const [records, setRecords] = useState<PolicyRecord[] | null>(null);
  const [yearMonth, setYearMonth] = useState("");
  const [policyName, setPolicyName] = useState("");
  const [baseRate, setBaseRate] = useState("");
  const [unitRate, setUnitRate] = useState("");
  const [effectiveDate, setEffectiveDate] = useState("");
  const [active, setActive] = useState(true);
  const [statusPolicyId, setStatusPolicyId] = useState("");
  const [statusActive, setStatusActive] = useState(true);
  const [currentPolicy, setCurrentPolicy] = useState<PolicyRecord | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const createPolicyValid =
    policyName.trim().length > 0 &&
    isNonNegativeNumber(baseRate) &&
    isNonNegativeNumber(unitRate) &&
    hasDateValue(effectiveDate);
  const updatePolicyValid = isPositiveInteger(statusPolicyId);

  async function loadPolicies() {
    setLoading(true);
    setError(null);
    setMessage(null);

    try {
      const response = await apiFetch<PolicyRecord[]>("/api/admin/policies");
      setRecords(response);
    } catch (caughtError) {
      setError(getErrorMessage(caughtError, "정책 목록 조회 중 오류가 발생했습니다."));
      setRecords(null);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadPolicies();
  }, []);

  async function handleCurrentPolicyLookup() {
    setError(null);
    setCurrentPolicy(null);

    try {
      const response = await apiFetch<PolicyRecord>(`/api/admin/policies/current?yearMonth=${encodeURIComponent(yearMonth)}`);
      setCurrentPolicy(response);
    } catch (caughtError) {
      setError(getErrorMessage(caughtError, "현재 적용 정책 조회 중 오류가 발생했습니다."));
    }
  }

  return (
    <AdminPageGuard>
      <section className="card">
        <div className="eyebrow">Admin</div>
        <h1 className="title">요금 정책 목록</h1>
        <p className="muted">전체 정책 목록과 특정 월 기준 현재 적용 정책 조회를 함께 확인합니다.</p>

        <div className="sectionSplit">
        <FormSection eyebrow="Create Policy" hint="요금은 0 이상, 발효일은 날짜 형식이어야 합니다.">
          <div className="form">
            <div className="field">
              <label htmlFor="policy-name">policyName</label>
              <input id="policy-name" value={policyName} onChange={(event) => setPolicyName(event.target.value)} />
              {!policyName.trim() && policyName.length > 0 && <small>정책 이름이 필요합니다.</small>}
            </div>
            <div className="field">
              <label htmlFor="policy-base-rate">baseRate</label>
              <input id="policy-base-rate" value={baseRate} onChange={(event) => setBaseRate(event.target.value)} />
              {!isNonNegativeNumber(baseRate) && baseRate && <small>0 이상 숫자여야 합니다.</small>}
            </div>
            <div className="field">
              <label htmlFor="policy-unit-rate">unitRate</label>
              <input id="policy-unit-rate" value={unitRate} onChange={(event) => setUnitRate(event.target.value)} />
              {!isNonNegativeNumber(unitRate) && unitRate && <small>0 이상 숫자여야 합니다.</small>}
            </div>
            <div className="field">
              <label htmlFor="policy-effective-date">effectiveDate</label>
              <input id="policy-effective-date" type="date" value={effectiveDate} onChange={(event) => setEffectiveDate(event.target.value)} />
              {!hasDateValue(effectiveDate) && effectiveDate && <small>발효일이 필요합니다.</small>}
            </div>
            <div className="field">
              <label htmlFor="policy-active">active</label>
              <select id="policy-active" value={String(active)} onChange={(event) => setActive(event.target.value === "true")}>
                <option value="true">true</option>
                <option value="false">false</option>
              </select>
            </div>
            <div className="buttonRow">
              <button
                className="button"
                disabled={!createPolicyValid}
                onClick={async () => {
                  setError(null);
                  setMessage(null);
                  try {
                    const created = await apiFetch<PolicyRecord>("/api/admin/policies", {
                      method: "POST",
                      body: JSON.stringify({
                        policyName,
                        baseRate,
                        unitRate,
                        effectiveDate,
                        active,
                      }),
                    });
                    setMessage(`정책 ${created.policyId} 번이 생성되었습니다.`);
                    await loadPolicies();
                  } catch (caughtError) {
                    setError(getErrorMessage(caughtError, "정책 생성 중 오류가 발생했습니다."));
                  }
                }}
                type="button"
              >
                정책 등록
              </button>
            </div>
          </div>
        </FormSection>

        <FormSection eyebrow="Update Policy Status" hint="상태를 바꿀 정책 ID만 정확히 넣으면 됩니다.">
          <div className="form">
            <div className="field">
              <label htmlFor="policy-status-id">policyId</label>
              <input id="policy-status-id" value={statusPolicyId} onChange={(event) => setStatusPolicyId(event.target.value)} />
              {!isPositiveInteger(statusPolicyId) && statusPolicyId && <small>양의 정수 policyId가 필요합니다.</small>}
            </div>
            <div className="field">
              <label htmlFor="policy-status-active">active</label>
              <select id="policy-status-active" value={String(statusActive)} onChange={(event) => setStatusActive(event.target.value === "true")}>
                <option value="true">true</option>
                <option value="false">false</option>
              </select>
            </div>
            <div className="buttonRow">
              <button
                className="ghostButton"
                disabled={!updatePolicyValid}
                onClick={async () => {
                  setError(null);
                  setMessage(null);
                  try {
                    const updated = await apiFetch<PolicyRecord>(`/api/admin/policies/${statusPolicyId}/active`, {
                      method: "PATCH",
                      body: JSON.stringify({ active: statusActive }),
                    });
                    setMessage(`정책 ${updated.policyId} 번 상태를 변경했습니다.`);
                    await loadPolicies();
                  } catch (caughtError) {
                    setError(getErrorMessage(caughtError, "정책 상태 변경 중 오류가 발생했습니다."));
                  }
                }}
                type="button"
              >
                상태 변경
              </button>
            </div>
          </div>
        </FormSection>
        </div>

      <div className="filters">
        <div className="field">
          <label htmlFor="policy-yearMonth">현재 적용 정책 조회 월</label>
          <input id="policy-yearMonth" placeholder="예: 2026-03" value={yearMonth} onChange={(event) => setYearMonth(event.target.value)} />
          {!isValidYearMonth(yearMonth) && yearMonth && <small>`yyyy-MM` 형식이어야 합니다.</small>}
        </div>
      </div>

      <div className="tableActions">
        <div className="inlineActions">
          <button className="button" onClick={() => void loadPolicies()} type="button">목록 새로고침</button>
          <button className="ghostButton" disabled={!isValidYearMonth(yearMonth)} onClick={() => void handleCurrentPolicyLookup()} type="button">현재 정책 조회</button>
        </div>
        <span className="muted">총 {records?.length ?? 0}건</span>
      </div>

        <FeedbackStack
          emptyMessage="등록된 정책이 없습니다."
          errorMessage={error}
          loadingMessage={loading ? "정책 목록을 불러오는 중입니다." : null}
          showEmpty={!loading && (records?.length ?? 0) === 0}
          successMessage={message}
        />
        {currentPolicy && (
          <div className="success">
            현재 적용 정책: {currentPolicy.policyName} / 기본요금 {formatAmount(currentPolicy.baseRate)} / 단가 {formatAmount(currentPolicy.unitRate)}
          </div>
        )}

        {records && records.length > 0 && (
          <div className="tableWrap">
            <table className="userTable">
              <thead>
                <tr>
                  <th>policyId</th>
                  <th>policyName</th>
                  <th>baseRate</th>
                  <th>unitRate</th>
                  <th>effectiveDate</th>
                  <th>active</th>
                </tr>
              </thead>
              <tbody>
                {records.map((record) => (
                  <tr key={record.policyId}>
                    <td className="mono">{record.policyId}</td>
                    <td>{record.policyName}</td>
                    <td>{formatAmount(record.baseRate)}</td>
                    <td>{formatAmount(record.unitRate)}</td>
                    <td>{formatDate(record.effectiveDate)}</td>
                    <td>
                      <span className={`statusPill ${record.active ? "" : "inactive"}`}>{record.active ? "ACTIVE" : "INACTIVE"}</span>
                    </td>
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
