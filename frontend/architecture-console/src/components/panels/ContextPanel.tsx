import type { ContextSection } from "@/lib/architecture-data";

type ContextPanelProps = {
  title: string;
  subtitle: string;
  sections: ContextSection[];
};

export function ContextPanel({ title, subtitle, sections }: ContextPanelProps) {
  return (
    <div className="context-panel serious-panel">
      <div className="context-header">
        <div>
          <h3>{title}</h3>
          <p>{subtitle}</p>
        </div>
      </div>

      <div className="context-sections">
        {sections.map((section) => (
          <section key={section.title} className="context-section">
            <h4>{section.title}</h4>
            <div className="context-card-grid">
              {section.cards.map((card) => (
                <article key={`${section.title}-${card.title}`} className={`context-card ${card.tone ?? "neutral"}`}>
                  <strong className="context-card-title">{card.title}</strong>
                  <p className="context-card-body">{card.body}</p>
                </article>
              ))}
            </div>
          </section>
        ))}
      </div>
    </div>
  );
}
