import { useMemo, useState } from "react";
import { DiagramCanvas } from "@/components/diagram/DiagramCanvas";
import { InspectorPanel } from "@/components/panels/InspectorPanel";
import { ContextPanel } from "@/components/panels/ContextPanel";
import {
  buildHighLevelDiagram,
  buildLowLevelDiagram,
  inspectorCatalog,
  lensOptions,
  type DiagramLens,
  type InspectorItem,
  type LowLevelViewId
} from "@/lib/architecture-data";

const lowLevelOptions: Array<{ id: LowLevelViewId; label: string }> = [
  { id: "incident-command", label: "Incident command" },
  { id: "reporting-query", label: "Reporting projection" },
  { id: "sla-eventing", label: "SLA eventing" }
];

export function ArchitectureConsole() {
  const [inspector, setInspector] = useState<InspectorItem>(inspectorCatalog["hld-overview"]);
  const [highLevelLens, setHighLevelLens] = useState<DiagramLens>("all");
  const [lowLevelView, setLowLevelView] = useState<LowLevelViewId>("incident-command");

  const highLevelDiagram = useMemo(() => buildHighLevelDiagram(highLevelLens), [highLevelLens]);
  const lowLevel = useMemo(() => buildLowLevelDiagram(lowLevelView), [lowLevelView]);

  function handleInspectorSelection(inspectorId: string) {
    const item = inspectorCatalog[inspectorId];
    if (item) {
      setInspector(item);
    }
  }

  return (
    <div className="gallery-app">
      <header className="gallery-header">
        <div className="gallery-brand">
          <span className="gallery-kicker">Architecture board</span>
          <h1>Asynchronous Incident Management System</h1>
          <p>
            A cleaner visual reference for the platform topology and the code-level execution paths behind incident writes,
            event propagation, projection maintenance, and SLA state transitions.
          </p>
        </div>

        <div className="gallery-header-side">
          <nav className="gallery-nav">
            <a href="#hld">System topology</a>
            <a href="#lld">Execution design</a>
          </nav>

          <section className="hero-summary-card serious-panel">
            <span className="panel-tag">Reading guide</span>
            <h3>How to read the board</h3>
            <div className="hero-summary-grid">
              <article>
                <strong>Boundary order</strong>
                <p>Read left to right: caller, edge, service ownership, persistence, async transport, and observability.</p>
              </article>
              <article>
                <strong>Solid connectors</strong>
                <p>Synchronous reads or writes where the caller waits for a direct answer.</p>
              </article>
              <article>
                <strong>Dashed connectors</strong>
                <p>Asynchronous propagation through Kafka and outbox-driven recovery boundaries.</p>
              </article>
              <article>
                <strong>Inspector panel</strong>
                <p>Select any node to read its responsibility, coupling reason, and failure behavior.</p>
              </article>
            </div>
            <div className="hero-legend">
              <div className="hero-legend-row"><span className="legend-swatch solid"></span><span>Sync path</span></div>
              <div className="hero-legend-row"><span className="legend-swatch dashed"></span><span>Async path</span></div>
              <div className="hero-legend-row"><span className="legend-swatch muted"></span><span>Platform / telemetry path</span></div>
            </div>
          </section>
        </div>
      </header>

      <main className="gallery-main">
        <section id="hld" className="gallery-section">
          <div className="section-intro">
            <div>
              <span className="section-label">System view</span>
              <h2>High-level architecture</h2>
            </div>
            <p>
              Read the platform by ownership boundary: ingress, service ownership, service-owned data, asynchronous transport,
              and operational visibility. The lens controls isolate sync flow, async flow, or platform concerns.
            </p>
          </div>

          <div className="gallery-stage">
            <div className="gallery-diagram-column">
              <div className="gallery-stage-head">
                <div>
                  <span className="stage-tag">Topology</span>
                  <h3>Distributed service map</h3>
                  <p>Ingress, service ownership, storage boundaries, event propagation, and monitoring in one view.</p>
                </div>
                <div className="segmented-controls">
                  {lensOptions.map((lens) => (
                    <button key={lens.id} className={highLevelLens === lens.id ? "active" : ""} onClick={() => setHighLevelLens(lens.id)}>
                      {lens.label}
                    </button>
                  ))}
                </div>
              </div>

              <DiagramCanvas
                title="HLD diagram"
                subtitle="Select a node to inspect responsibility, coupling decisions, failure behavior, and scaling consequences."
                nodes={highLevelDiagram.nodes}
                edges={highLevelDiagram.edges}
                onInspectorSelect={handleInspectorSelection}
              />
            </div>

            <aside className="gallery-side-column">
              <InspectorPanel item={inspector} />
            </aside>
          </div>

          <div>
            <ContextPanel
              title="Architectural reading notes"
              subtitle="The main design consequences worth noticing while reading the topology."
              sections={highLevelDiagram.context}
            />
          </div>
        </section>

        <section id="lld" className="gallery-section">
          <div className="section-intro">
            <div>
              <span className="section-label">Service internals</span>
              <h2>Low-level execution design</h2>
            </div>
            <p>
              Follow the actual execution path through transport contracts, controller boundaries, service orchestration,
              persistence, outbox handling, consumer logic, and recovery boundaries.
            </p>
          </div>

          <div className="gallery-stage">
            <div className="gallery-diagram-column">
              <div className="gallery-stage-head">
                <div>
                  <span className="stage-tag">Execution maps</span>
                  <h3>{lowLevel.title}</h3>
                  <p>{lowLevel.caption}</p>
                </div>
                <div className="segmented-controls">
                  {lowLevelOptions.map((option) => (
                    <button key={option.id} className={lowLevelView === option.id ? "active" : ""} onClick={() => setLowLevelView(option.id)}>
                      {option.label}
                    </button>
                  ))}
                </div>
              </div>

              <DiagramCanvas
                title="LLD diagram"
                subtitle="Study the concrete code boundaries: transport, business rules, persistence, outbox handling, Kafka, and recovery."
                nodes={lowLevel.diagram.nodes}
                edges={lowLevel.diagram.edges}
                onInspectorSelect={handleInspectorSelection}
              />
            </div>

            <aside className="gallery-side-column">
              <InspectorPanel item={inspector} />
            </aside>
          </div>

          <div>
            <ContextPanel
              title="Execution notes"
              subtitle="Code-level reasoning for the selected path through the system."
              sections={lowLevel.diagram.context}
            />
          </div>
        </section>
      </main>
    </div>
  );
}
