// Base URL of the backend API.
// In Docker the frontend is served by nginx, which proxies /api/* to the backend container,
// so a relative path is used and the browser never needs to know the backend's address.
// The Vite dev server (npm run dev) proxies /api the same way (see vite.config.js).
export const API_URL = import.meta.env.VITE_API_URL || "/api";
