import axios from "axios";

// Single shared Axios instance used across the entire React app
// Uses VITE_API_BASE_URL in production (set in Vercel), or localhost:8080 locally
const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8080",
  headers: {
    "Content-Type": "application/json",
  },
});

// Request interceptor: automatically attach JWT Bearer token if present
axiosClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem("token");
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response interceptor: on 401 (expired/invalid token), clear auth and redirect to /login
axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const requestUrl = error.config?.url || "";

    // Skip redirect for failed login attempts so the user sees "Invalid email or password"
    if (status === 401 && !requestUrl.includes("/api/auth/login")) {
      localStorage.removeItem("token");
      localStorage.removeItem("user");
      if (window.location.pathname !== "/login") {
        window.location.href = "/login";
      }
    }
    return Promise.reject(error);
  }
);

/**
 * Helper to turn backend ErrorResponse JSON into a readable message.
 */
export function getErrorMessage(error, fallback = "Something went wrong. Please try again.") {
  const data = error.response?.data;
  if (!data) {
    return error.message || fallback;
  }
  if (data.fieldErrors && Object.keys(data.fieldErrors).length > 0) {
    return Object.values(data.fieldErrors).join(" | ");
  }
  return data.message || fallback;
}

export default axiosClient;
