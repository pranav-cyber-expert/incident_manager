import type { CSSProperties, MouseEvent } from "react";
import { useState } from "react";
import { Handle, Position, type NodeProps } from "@xyflow/react";

type ArchitectureNodeData = {
  title: string;
  subtitle: string;
  category: string;
  tone?: "neutral" | "success" | "warning" | "failure" | "async" | "platform";
  dimmed?: boolean;
};

export function ArchitectureNode({ data, selected }: NodeProps) {
  const node = data as ArchitectureNodeData;
  const [transform, setTransform] = useState<CSSProperties["transform"]>("translate3d(0px, 0px, 0px)");

  function handleMove(event: MouseEvent<HTMLDivElement>) {
    const rect = event.currentTarget.getBoundingClientRect();
    const x = ((event.clientX - rect.left) / rect.width - 0.5) * 4;
    const y = ((event.clientY - rect.top) / rect.height - 0.5) * 4;
    setTransform(`translate3d(${x}px, ${y}px, 0)`);
  }

  function resetTransform() {
    setTransform("translate3d(0px, 0px, 0px)");
  }

  return (
    <div
      className={`architecture-node ${node.tone ?? "neutral"} ${node.dimmed ? "dimmed" : ""} ${selected ? "selected" : ""}`}
      onMouseMove={handleMove}
      onMouseLeave={resetTransform}
      style={{ transform }}
    >
      <Handle id="left-target" type="target" position={Position.Left} className="architecture-handle" />
      <Handle id="left-source" type="source" position={Position.Left} className="architecture-handle" />
      <Handle id="right-target" type="target" position={Position.Right} className="architecture-handle" />
      <Handle id="right-source" type="source" position={Position.Right} className="architecture-handle" />
      <Handle id="top-target" type="target" position={Position.Top} className="architecture-handle" />
      <Handle id="top-source" type="source" position={Position.Top} className="architecture-handle" />
      <Handle id="bottom-target" type="target" position={Position.Bottom} className="architecture-handle" />
      <Handle id="bottom-source" type="source" position={Position.Bottom} className="architecture-handle" />
      <div className="architecture-node-meta">{node.category}</div>
      <strong className="architecture-node-title">{node.title}</strong>
      <span className="architecture-node-subtitle">{node.subtitle}</span>
    </div>
  );
}
