

const BASE_URL = '/api/v1';

export const API_CONFIG = {
    AUTH: {
        REGISTER: `${BASE_URL}/auth/register` as const,
        LOGIN: `${BASE_URL}/auth/login` as const,
        LOGOUT: `${BASE_URL}/auth/logout` as const,
        REFRESH: `${BASE_URL}/auth/refresh` as const,
    } as const,
    USERS: {
        ME: `${BASE_URL}/users/me`,
    } as const,
    CITIES: `${BASE_URL}/cities` as const,
    MATCHES: `${BASE_URL}/matches` as const,
    HOTELS: `${BASE_URL}/hotels` as const,
    RESTAURANTS: `${BASE_URL}/restaurants` as const,
    TRANSPORT: `${BASE_URL}/transport` as const,
    PLACES: `${BASE_URL}/places` as const,
    TRIPS: `${BASE_URL}/trips` as const,
    REVIEWS: `${BASE_URL}/reviews` as const,
    COMMUNITY: `${BASE_URL}/community` as const,
    CHAT: `${BASE_URL}/chat` as const,
    ADMIN: `${BASE_URL}/admin` as const,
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