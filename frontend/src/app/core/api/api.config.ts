

const BASE_URL = '/api/v1';

export const API_CONFIG = {
    AUTH: {
        REGISTER: `${BASE_URL}/auth/register`,
        LOGIN: `${BASE_URL}/auth/login`,
        LOGOUT: `${BASE_URL}/auth/logout`,
        REFRESH: `${BASE_URL}/auth/refresh`,
    },
    USERS: {
        ME: `${BASE_URL}/users/me`,
    },
    CITIES: `${BASE_URL}/cities`,
    HOTELS: `${BASE_URL}/hotels`,
    RESTAURANTS: `${BASE_URL}/restaurants`,
    TRANSPORT: `${BASE_URL}/transport`,
    PLACES: `${BASE_URL}/places`,
    TRIPS: `${BASE_URL}/trips`,
    REVIEWS: `${BASE_URL}/reviews`,
    COMMUNITY: `${BASE_URL}/community`,
    CHAT: `${BASE_URL}/chat`,
    ADMIN: `${BASE_URL}/admin`,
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
    API_CONFIG.HOTELS,
    API_CONFIG.RESTAURANTS,
    API_CONFIG.TRANSPORT,
    API_CONFIG.PLACES,
    API_CONFIG.REVIEWS,
    API_CONFIG.COMMUNITY,
];