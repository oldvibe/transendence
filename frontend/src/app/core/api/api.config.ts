

const BASE_URL = '/api/v1';

export const API_CONFIG = {
    BASE_URL: BASE_URL,
    AUTH: {
        REGISTER: '/auth/register' as const,
        LOGIN: '/auth/login' as const,
        LOGOUT: '/auth/logout' as const,
        REFRESH: '/auth/refresh' as const,
    } as const,
    USERS: {
        ME: '/users/me',
    } as const,
    CITIES: '/cities' as const,
    MATCHES: '/matches' as const,
    HOTELS: '/hotels' as const,
    RESTAURANTS: '/restaurants' as const,
    TRANSPORT: '/transport' as const,
    PLACES: '/places' as const,
    TRIPS: '/trips' as const,
    REVIEWS: '/reviews' as const,
    COMMUNITY: '/community' as const,
    CHAT: '/chat' as const,
    ADMIN: '/admin' as const,
    PUBLIC: [] as string[],

    isPublicEndpoint(endpoint: string): boolean {
        return API_CONFIG.PUBLIC.some((PUBLICEndpoint) => endpoint.startsWith(PUBLICEndpoint));
    },
    isAuthEndpoint(endpoint: string): boolean {
        return endpoint.startsWith(API_CONFIG.AUTH.REGISTER)
            || endpoint.startsWith(API_CONFIG.AUTH.LOGIN)
            || endpoint.startsWith(API_CONFIG.AUTH.LOGOUT)
            || endpoint.startsWith(API_CONFIG.AUTH.REFRESH);
    },

    isApiEndpoint(endpoint: string): boolean {
        return endpoint.startsWith(BASE_URL);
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
    API_CONFIG.AUTH.REFRESH,
    API_CONFIG.CITIES,
    API_CONFIG.MATCHES,
    API_CONFIG.HOTELS,
    API_CONFIG.RESTAURANTS,
    API_CONFIG.TRANSPORT,
    API_CONFIG.PLACES,
    API_CONFIG.REVIEWS,
    API_CONFIG.COMMUNITY,
];
