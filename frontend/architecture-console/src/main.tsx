import React from "react";
import ReactDOM from "react-dom/client";
import Lenis from "lenis";
import App from "./app/App";
import "./styles/global.css";

const prefersReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");

if (!prefersReducedMotion.matches) {
  const lenis = new Lenis({
    duration: 1.15,
    smoothWheel: true,
    autoRaf: false
  });

  function raf(time: number) {
    lenis.raf(time);
    requestAnimationFrame(raf);
  }

  requestAnimationFrame(raf);
}

ReactDOM.createRoot(document.getElementById("root") as HTMLElement).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
);
