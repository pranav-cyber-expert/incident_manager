import type { InspectorItem } from "@/lib/architecture-data";

type InspectorPanelProps = {
  item: InspectorItem;
};

export function InspectorPanel({ item }: InspectorPanelProps) {
  return (
    <div className="inspector-panel serious-panel">
      <div className="panel-meta">
        <span className="panel-tag">{item.category}</span>
      </div>
      <h3 className="inspector-title">{item.title}</h3>
      <p className="panel-summary">{item.summary}</p>
      <div className="inspector-sections">
        {item.sections.map((section) => (
          <section key={section.label} className="inspector-section">
            <h4>{section.label}</h4>
            <ul>
              {section.items.map((entry) => (
                <li key={entry}>{entry}</li>
              ))}
            </ul>
          </section>
        ))}
      </div>
    </div>
  );
}
