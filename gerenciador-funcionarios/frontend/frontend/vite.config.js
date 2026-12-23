import { defineConfig } from "vitest/config";
import react from "@vitejs/plugin-react";

const server = {
  host: "127.0.0.1", port: 3000, strictPort: true,
  proxy: { "^/(api/|auth/|v3/api-docs)": "http://127.0.0.1:19132" },
};

export default defineConfig({
  plugins: [react()],
  server,
  preview: server,
  test: { environment: "jsdom", setupFiles: "./src/setupTests.js" },
});
