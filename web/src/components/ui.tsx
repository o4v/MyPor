import type { ReactNode } from "react";
import { say } from "../lib/audio";
import { useT } from "../lib/i18n";

export function SpeakButtons({ text }: { text: string }) {
  const t = useT();
  if (!text) return null;
  return (
    <span className="row" style={{ gap: 4 }}>
      <button className="btn ghost small" onClick={() => say(text)} aria-label={t("common.listen")}>
        {t("common.listen")}
      </button>
      <button className="btn ghost small" onClick={() => say(text, true)} aria-label={t("common.slow")}>
        0.6x
      </button>
    </span>
  );
}

export function Section({
  title,
  children,
  actions,
}: {
  title?: string;
  children: ReactNode;
  actions?: ReactNode;
}) {
  return (
    <section className="card">
      {(title || actions) && (
        <div className="row spread" style={{ marginBottom: 8 }}>
          {title ? <h2 className="h3">{title}</h2> : <span />}
          {actions}
        </div>
      )}
      {children}
    </section>
  );
}

export function Bar({ value, max }: { value: number; max: number }) {
  const pct = max <= 0 ? 0 : Math.min(100, Math.round((value / max) * 100));
  return (
    <div className="progress" role="progressbar" aria-valuenow={pct} aria-valuemin={0} aria-valuemax={100}>
      <i style={{ width: `${pct}%` }} />
    </div>
  );
}

export function Stat({ label, value, hint }: { label: string; value: string | number; hint?: string }) {
  return (
    <div className="card flat" style={{ padding: 12 }}>
      <div className="stat-value mono">{value}</div>
      <div className="tiny muted">{label}</div>
      {hint ? <div className="tiny muted">{hint}</div> : null}
    </div>
  );
}
