// Relative on purpose: production builds are served by nginx, which proxies /api to
// the backend. Same origin, so no CORS and no hardcoded host to change per deployment.
export const environment = {
  production: true,
  apiUrl: '/api'
};
