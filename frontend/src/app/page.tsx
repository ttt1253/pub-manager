import Link from "next/link";

const quickLinks = [
  ["/signup", "회원가입 시작", "새 사용자 계정 생성"],
  ["/me", "내 정보 확인", "세션과 권한 상태 점검"],
  ["/user/usages", "내 사용량 조회", "사용자 화면 확인"],
  ["/admin/users", "관리자 콘솔", "운영자 화면 시작"],
];

const highlights = [
  ["인증", "세션 기반 로그인"],
  ["정산", "사용량부터 납부까지"],
  ["운영", "관리자 콘솔과 배치"],
];

export default function HomePage() {
  return (
    <>
      <section className="hero">
        <article className="heroCard primary">
          <div className="heroBadge">Service Dashboard</div>
          <h1 className="heroTitle">공공 요금 운영을 더 단순하게.</h1>
          <p className="heroText">
            PubManager는 사용량 기록, 청구 생성, 납부 처리, 정책 관리, 배치 실행까지
            하나의 흐름으로 연결된 공공 요금 관리 시스템입니다.
          </p>
          <div className="heroActions">
            <Link className="button" href="/login">
              서비스 시작하기
            </Link>
            <Link className="ghostButton" href="/signup">
              새 계정 만들기
            </Link>
          </div>
        </article>
        <article className="heroCard secondary">
          <div className="eyebrow">Overview</div>
          <h2 className="title">핵심 기능</h2>
          <div className="heroList minimal">
            {highlights.map(([title, desc]) => (
              <div className="heroListItem simple" key={title}>
                <strong>{title}</strong>
                <span className="muted">{desc}</span>
              </div>
            ))}
          </div>
        </article>
      </section>

      <section className="grid">
        <article className="card">
          <div className="eyebrow">Quick Start</div>
          <h2 className="title">처음 보는 사람을 위한 시작 경로</h2>
          <div className="stack tight">
            {quickLinks.map(([href, title, desc]) => (
              <Link className="ghostButton" href={href} key={href}>
                {title} · {desc}
              </Link>
            ))}
          </div>
        </article>

        <article className="card">
          <div className="eyebrow">Structure</div>
          <h2 className="title">서비스 구조</h2>
          <div className="detailList">
            <div className="detailItem">
              <span>사용자 영역</span>
              <strong>로그인, 내 정보, 내 사용량, 내 청구, 내 납부</strong>
            </div>
            <div className="detailItem">
              <span>관리자 영역</span>
              <strong>사용자, 사용량, 정책, 청구, 납부, 배치</strong>
            </div>
            <div className="detailItem">
              <span>연동 방식</span>
              <strong>Next.js 프록시 + Spring Session 인증</strong>
            </div>
            <div className="detailItem">
              <span>백엔드 주소</span>
              <strong>http://localhost:8080</strong>
            </div>
            <div className="detailItem">
              <span>프론트 주소</span>
              <strong>http://localhost:3000</strong>
            </div>
          </div>
        </article>
      </section>
    </>
  );
}
