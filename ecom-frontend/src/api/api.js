import axios from "axios";

const BACKEND_BASE = import.meta.env.VITE_BACK_END_URL || "http://localhost:8080";

const api = axios.create({
  baseURL: `${BACKEND_BASE}/api`,
  withCredentials: true,
});

api.interceptors.request.use(
  (config) => {
    try {
      const rawAuth = localStorage.getItem("auth");
      if (rawAuth) {
        const parsed = JSON.parse(rawAuth);
        if (parsed?.jwtToken) {
          config.headers = config.headers || {};
          config.headers.Authorization = `Bearer ${parsed.jwtToken}`;
        }
      }
    } catch {
      // ignore invalid stored auth
    }
    return config;
  },
  (error) => Promise.reject(error)
);

export const extractErrorMessage = (error, fallback = "Something went wrong") => {
  return (
    error?.response?.data?.error?.message ||
    error?.response?.data?.message ||
    error?.response?.data?.description ||
    error?.message ||
    fallback
  );
};

export const resolveImageUrl = (image) => {
  if (!image) return `${BACKEND_BASE}/images/default.svg`;
  if (image.startsWith("http://") || image.startsWith("https://")) {
    return image;
  }
  return `${BACKEND_BASE}/images/${image}`;
};

export default api;
