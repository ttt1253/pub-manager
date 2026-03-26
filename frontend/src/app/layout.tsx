import Link from "next/link";
import "./globals.css";
import type { Metadata } from "next";
import { ReactNode } from "react";
import { SessionBar } from "@/components/SessionBar";
import { TopNavigation } from "@/components/TopNavigation";

export const metadata: Metadata = {
  title: "PubManager Frontend",
  description: "Public Utility Usage & Billing Management System frontend",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="ko">
      <body>
        <div className="shell">
          <header className="topbar">
            <div className="brandBlock">
              <Link className="brand" href="/">
                PubManager
              </Link>
              <div className="brandSub">Public Utility Usage & Billing</div>
            </div>
            <TopNavigation />
          </header>
          <SessionBar />
          {children}
        </div>
      </body>
    </html>
  );
}
