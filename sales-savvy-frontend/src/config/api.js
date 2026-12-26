// Single place for the backend base URL.
// Local dev:  VITE_API_URL=http://localhost:8080/api   (from .env)
// Production: VITE_API_URL=/api                        (set in Vercel; vercel.json proxies /api to Render)
export const API_BASE = import.meta.env.VITE_API_URL || "http://localhost:8080/api";
