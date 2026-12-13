

const BASE_URL = '/api/v1';

const withoutQueryOrFragment = (endpoint: string): string => endpoint.split(/[?#]/, 1)[0];

const relativeApiPath = (endpoint: string): string => {
  const path = withoutQueryOrFragment(endpoint);
  return path.startsWith(BASE_URL) ? path.slice(BASE_URL.length) || '/' : path;
};

export const API_CONFIG = {
    BASE_URL: BASE_URL,
    AUTH: {
        CSRF: '/auth/csrf' as const,
        REGISTER: '/auth/register' as const,
        LOGIN: '/auth/login' as const,
        GOOGLE: '/auth/google' as const,
        TWO_FACTOR_SETUP: '/auth/2fa/setup' as const,
        TWO_FACTOR_ENABLE: '/auth/2fa/enable' as const,
        TWO_FACTOR_DISABLE: '/auth/2fa/disable' as const,
        TWO_FACTOR_VERIFY: '/auth/2fa/verify' as const,
        LOGOUT: '/auth/logout' as const,
        REFRESH: '/auth/refresh' as const,
    } as const,
    USERS: {
        ME: '/users/me',
        AVATAR: '/users/me/avatar',
        CHANGE_EMAIL: '/users/me/email',
        CHANGE_PASSWORD: '/users/me/password',
    } as const,
    CITIES: '/cities' as const,
    MATCHES: '/matches' as const,
    HOTELS: '/hotels' as const,
    RESTAURANTS: '/restaurants' as const,
    TRANSPORT: '/transport' as const,
    PLACES: '/places' as const,
    TRIPS: '/trips' as const,
    COMMUNITY: '/community' as const,
    CHAT: '/chat' as const,
    ADMIN: '/admin' as const,
    PUBLIC: [] as string[],

    isPublicEndpoint(endpoint: string): boolean {
        const path = relativeApiPath(endpoint);
        return API_CONFIG.PUBLIC.some((publicEndpoint) =>
            path === publicEndpoint || path.startsWith(`${publicEndpoint}/`));
    },
    isAuthEndpoint(endpoint: string): boolean {
      const path = relativeApiPath(endpoint);
      return Object.values(API_CONFIG.AUTH).some((authEndpoint) => path === authEndpoint);
    },

    isApiEndpoint(endpoint: string): boolean {
        const path = withoutQueryOrFragment(endpoint);
        return path === BASE_URL || path.startsWith(`${BASE_URL}/`);
    },

    matchesApiRoute(endpoint: string, route: string): boolean {
        return relativeApiPath(endpoint) === route;
    },

    joinPaths(...paths: string[]): string {
        return paths.map((path, index) => {
            if (index === 0) {
                return path.replace(/\/+$/, ''); // Remove trailing slashes from the first path
            } else {
                return path.replace(/^\/+|\/+$/g, ''); // Remove leading and trailing slashes from subsequent paths
            }
        }).join('');
    }
};

API_CONFIG.PUBLIC = [
    API_CONFIG.AUTH.REGISTER,
    API_CONFIG.AUTH.LOGIN,
    API_CONFIG.AUTH.GOOGLE,
    API_CONFIG.AUTH.REFRESH,
    API_CONFIG.AUTH.TWO_FACTOR_VERIFY,
    API_CONFIG.CITIES,
    API_CONFIG.MATCHES,
    API_CONFIG.HOTELS,
    API_CONFIG.RESTAURANTS,
    API_CONFIG.TRANSPORT,
    API_CONFIG.PLACES,
];
