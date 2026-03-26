import { ReactNode } from "react";

interface FormSectionProps {
  eyebrow: string;
  title?: string;
  hint?: string;
  children: ReactNode;
}

export function FormSection({ eyebrow, title, hint, children }: FormSectionProps) {
  return (
    <article className="card">
      <div className="eyebrow">{eyebrow}</div>
      {title && <h2 className="title">{title}</h2>}
      {hint && <p className="muted">{hint}</p>}
      {children}
    </article>
  );
}
