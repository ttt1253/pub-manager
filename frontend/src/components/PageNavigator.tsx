interface PageNavigatorProps {
  currentPage: number;
  totalPages: number;
  first: boolean;
  last: boolean;
  onPrevious: () => void;
  onNext: () => void;
}

export function PageNavigator({
  currentPage,
  totalPages,
  first,
  last,
  onPrevious,
  onNext,
}: PageNavigatorProps) {
  return (
    <div className="pagination">
      <span className="muted">
        페이지 {currentPage + 1} / {Math.max(totalPages, 1)}
      </span>
      <div className="inlineActions">
        <button className="miniButton" disabled={first} onClick={onPrevious} type="button">
          이전
        </button>
        <button className="miniButton" disabled={last} onClick={onNext} type="button">
          다음
        </button>
      </div>
    </div>
  );
}
