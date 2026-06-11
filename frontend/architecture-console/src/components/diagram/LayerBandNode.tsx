import type { NodeProps } from "@xyflow/react";

type LayerBandNodeData = {
  title: string;
  subtitle: string;
};

export function LayerBandNode({ data }: NodeProps) {
  const band = data as LayerBandNodeData;

  return (
    <div className="layer-band-node">
      <div className="layer-band-title">{band.title}</div>
      <div className="layer-band-subtitle">{band.subtitle}</div>
    </div>
  );
}
