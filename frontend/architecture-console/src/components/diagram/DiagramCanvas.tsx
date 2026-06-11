import { useEffect, useMemo, useRef, useState } from "react";
import {
  Background,
  Controls,
  ReactFlow,
  type Edge,
  type Node,
  type ReactFlowInstance
} from "@xyflow/react";
import { ArchitectureNode } from "@/components/diagram/ArchitectureNode";
import { LayerBandNode } from "@/components/diagram/LayerBandNode";

type DiagramCanvasProps = {
  title: string;
  subtitle: string;
  nodes: Node[];
  edges: Edge[];
  onInspectorSelect: (inspectorId: string) => void;
};

export function DiagramCanvas({ title, subtitle, nodes, edges, onInspectorSelect }: DiagramCanvasProps) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const [instance, setInstance] = useState<ReactFlowInstance | null>(null);
  const [isFullscreen, setIsFullscreen] = useState(false);

  useEffect(() => {
    const handler = () => {
      setIsFullscreen(document.fullscreenElement === containerRef.current);
      window.setTimeout(() => instance?.fitView({ padding: 0.16, duration: 400 }), 80);
    };

    document.addEventListener("fullscreenchange", handler);
    return () => document.removeEventListener("fullscreenchange", handler);
  }, [instance]);

  useEffect(() => {
    if (!instance) {
      return;
    }

    const timer = window.setTimeout(() => {
      instance.fitView({ padding: 0.16, duration: 400 });
    }, 120);

    return () => window.clearTimeout(timer);
  }, [instance, nodes, edges]);

  const nodeTypes = useMemo(
    () => ({
      architecture: ArchitectureNode,
      layerBand: LayerBandNode
    }),
    []
  );

  async function toggleFullscreen() {
    if (!containerRef.current) {
      return;
    }

    if (document.fullscreenElement === containerRef.current) {
      await document.exitFullscreen();
      return;
    }

    await containerRef.current.requestFullscreen();
  }

  return (
    <section ref={containerRef} className={`diagram-shell serious-panel ${isFullscreen ? "fullscreen" : ""}`}>
      <header className="diagram-shell-header">
        <div>
          <h3>{title}</h3>
          <p>{subtitle}</p>
        </div>
        <div className="diagram-shell-actions">
          <button className="diagram-action" onClick={() => instance?.fitView({ padding: 0.16, duration: 400 })}>
            Fit view
          </button>
          <button className="diagram-action primary" onClick={toggleFullscreen}>
            {isFullscreen ? "Exit fullscreen" : "Fullscreen"}
          </button>
        </div>
      </header>

      <div className="diagram-surface">
        <ReactFlow
          nodes={nodes}
          edges={edges}
          fitView
          minZoom={0.45}
          maxZoom={1.4}
          onInit={setInstance}
          nodeTypes={nodeTypes}
          nodesDraggable={false}
          panOnDrag
          preventScrolling={false}
          onNodeClick={(_, node) => {
            const inspectorId = String(node.data?.inspectorId ?? "");
            if (inspectorId) {
              onInspectorSelect(inspectorId);
            }
          }}
        >
          <Background color="rgba(9, 9, 11, 0.12)" gap={30} />
          <Controls position="bottom-right" />
        </ReactFlow>
      </div>
    </section>
  );
}
