import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
export default defineConfig({
  plugins: [react()],
  server: { host: "127.0.0.1", port: 5173, strictPort: true, proxy: {
    "/api/v1/auth": "http://127.0.0.1:8082",
    "/api/v1/orders": "http://127.0.0.1:8083"
  }}
});
