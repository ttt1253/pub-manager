"use client";

import { useEffect, useState } from "react";
import { apiFetch, getErrorMessage } from "@/lib/api";
import { PageResponse, UserStatus, UserSummary } from "@/lib/types";
import { AdminPageGuard } from "@/components/AdminPageGuard";
import { FeedbackStack } from "@/components/FeedbackStack";
import { PageNavigator } from "@/components/PageNavigator";

const statusOptions: UserStatus[] = ["ACTIVE", "INACTIVE", "LOCKED"];

export default function AdminUsersPage() {
  const [pageData, setPageData] = useState<PageResponse<UserSummary> | null>(null);
  const [page, setPage] = useState(0);
  const [size] = useState(10);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    async function loadUsers() {
      setLoading(true);
      setError(null);

      try {
        const users = await apiFetch<PageResponse<UserSummary>>(`/api/admin/users?page=${page}&size=${size}`);
        setPageData(users);
      } catch (caughtError) {
        setError(getErrorMessage(caughtError, "사용자 목록을 불러오지 못했습니다."));
        setPageData(null);
      } finally {
        setLoading(false);
      }
    }

    void loadUsers();
  }, [page, size]);

  async function handleStatusUpdate(userId: number, status: UserStatus) {
    setMessage(null);
    setError(null);

    try {
      const updated = await apiFetch<UserSummary>(`/api/admin/users/${userId}/status`, {
        method: "PATCH",
        body: JSON.stringify({ status }),
      });

      setPageData((current) =>
        current
          ? {
              ...current,
              content: current.content.map((user) => (user.userId === userId ? updated : user)),
            }
          : current,
      );
      setMessage(`${updated.loginId} 상태를 ${updated.status} 로 변경했습니다.`);
    } catch (caughtError) {
      setError(getErrorMessage(caughtError, "상태 변경 중 오류가 발생했습니다."));
    }
  }

  return (
    <AdminPageGuard>
      <section className="card">
        <div className="eyebrow">Admin</div>
        <h1 className="title">사용자 목록</h1>
        <p className="muted">`GET /api/admin/users` 와 `PATCH /api/admin/users/{`{userId}`}/status` 를 바로 확인하는 화면입니다.</p>

        <FeedbackStack
          errorMessage={error}
          loadingMessage={loading ? "사용자 목록을 불러오는 중입니다." : null}
          successMessage={message}
        />

        {pageData && (
          <>
            <table className="userTable">
              <thead>
                <tr>
                  <th>사용자</th>
                  <th>역할</th>
                  <th>상태</th>
                  <th>생성일</th>
                  <th>상태 변경</th>
                </tr>
              </thead>
              <tbody>
                {pageData.content.map((user) => (
                  <tr key={user.userId}>
                    <td>
                      <div className="userMeta">
                        <strong>{user.name}</strong>
                        <span>{user.loginId}</span>
                        <span>userId: {user.userId}</span>
                      </div>
                    </td>
                    <td>{user.role}</td>
                    <td>
                      <span className={`statusPill ${user.status === "ACTIVE" ? "" : user.status.toLowerCase()}`}>
                        {user.status}
                      </span>
                    </td>
                    <td>{new Date(user.createdAt).toLocaleString()}</td>
                    <td>
                      <div className="inlineActions">
                        {statusOptions.map((status) => (
                          <button
                            className="miniButton"
                            disabled={user.status === status}
                            key={`${user.userId}-${status}`}
                            onClick={() => handleStatusUpdate(user.userId, status)}
                            type="button"
                          >
                            {status}
                          </button>
                        ))}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>

            <PageNavigator
              currentPage={pageData.number}
              first={pageData.first}
              last={pageData.last}
              onNext={() => setPage((value) => value + 1)}
              onPrevious={() => setPage((value) => value - 1)}
              totalPages={pageData.totalPages}
            />
            <div className="muted">총 {pageData.totalElements}명</div>
          </>
        )}
      </section>
    </AdminPageGuard>
  );
}
