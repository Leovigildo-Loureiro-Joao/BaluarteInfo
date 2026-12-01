import { clearAuthSession, getAuthToken } from './auth.js';

export const API_BASE_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080';
const REFRESH_PATH = '/auth/refresh';
let refreshInFlight = null;

const refreshAuthToken = async () => {
  if (!getAuthToken()) return false;
  if (refreshInFlight) return refreshInFlight;
  refreshInFlight = (async () => {
    try {
      const response = await fetch(API_BASE_URL + REFRESH_PATH, {
        method: 'POST',
        credentials: 'include',
      });
      return response.ok;
    } catch {
      return false;
    } finally {
      refreshInFlight = null;
    }
  })();
  return refreshInFlight;
};

const doFetch = async (path, options = {}) => {
  const headers = new Headers(options.headers || {});
  headers.delete('Authorization');
  let body = options.body;
  if (body && !(body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
    if (typeof body !== 'string') body = JSON.stringify(body);
  }
  return fetch(API_BASE_URL + path, {
    ...options,
    credentials: 'include',
    headers,
    body,
  });
};

export const apiFetch = async (path, options = {}) => {
  const response = await doFetch(path, options);
  const shouldTryRefresh =
    response.status === 401 &&
    path !== REFRESH_PATH &&
    !['/auth/login', '/auth/register', '/auth/google'].includes(path) &&
    !options.__retry &&
    Boolean(getAuthToken());

  if (!shouldTryRefresh) return response;
  const refreshed = await refreshAuthToken();
  if (!refreshed) {
    clearAuthSession();
    if (typeof window !== 'undefined' && !window.location.pathname.startsWith('/auth/')) {
      window.location.assign('/auth/login');
    }
    return response;
  }
  return doFetch(path, { ...options, __retry: true });
};
