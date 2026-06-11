import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
import path from "path";

export default defineConfig({
  plugins: [react()],
  base: "/training/",
  resolve: {
    alias: {
      "@": path.resolve(__dirname, "./src")
    }
  },
  build: {
    outDir: path.resolve(__dirname, "../../services/api-gateway/src/main/resources/static/training"),
    emptyOutDir: true,
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.includes("@xyflow/react") || id.includes("gsap")) {
            return "vendor-flow";
          }

          if (id.includes("@react-three/") || id.includes("\\three\\") || id.includes("/three/")) {
            return "vendor-three";
          }

          if (
            id.includes("\\react\\") ||
            id.includes("/react/") ||
            id.includes("\\react-dom\\") ||
            id.includes("/react-dom/") ||
            id.includes("\\motion\\") ||
            id.includes("/motion/") ||
            id.includes("\\lenis\\") ||
            id.includes("/lenis/")
          ) {
            return "vendor-react";
          }

          return undefined;
        }
      }
    }
  }
});
