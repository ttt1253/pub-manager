interface FeedbackStackProps {
  loadingMessage?: string | null;
  successMessage?: string | null;
  errorMessage?: string | null;
  emptyMessage?: string | null;
  showEmpty?: boolean;
}

export function FeedbackStack({
  loadingMessage,
  successMessage,
  errorMessage,
  emptyMessage,
  showEmpty = false,
}: FeedbackStackProps) {
  return (
    <>
      {successMessage && <div className="success">{successMessage}</div>}
      {loadingMessage && <div className="notice">{loadingMessage}</div>}
      {errorMessage && <div className="error">{errorMessage}</div>}
      {showEmpty && emptyMessage && <div className="emptyState">{emptyMessage}</div>}
    </>
  );
}
