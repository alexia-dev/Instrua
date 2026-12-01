import React from "react";
import { createRoot } from "react-dom/client";
import ProductionApp from "./ProductionApp";
import App from "./App";
import GeminiMobilePreview from "./GeminiMobilePreview";
import "./styles.css";
import "./accessible-experience.css";

const params = new URLSearchParams(window.location.search);
const view = params.get("view");

createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    {view === "visual-demo" ? <App /> :
     view === "gemini-preview" ? <GeminiMobilePreview /> :
     <ProductionApp />}
  </React.StrictMode>
);
