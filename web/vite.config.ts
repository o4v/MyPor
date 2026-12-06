import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  // The curriculum JSON lives one level up so the Android app can ship the
  // exact same files as assets. Allow reading it from the parent folder.
  server: {
    host: "127.0.0.1",
    port: 5180,
    fs: { allow: [".."] },
  },
  build: { target: "es2020", outDir: "dist" },
});
