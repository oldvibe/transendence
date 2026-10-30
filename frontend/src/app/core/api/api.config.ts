

const BASE_URL = '/api/v1';
    

export const API_ENDPOINTS = {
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
    RESTRAURANTS: `${BASE_URL}/restaurants`,
    TRANSPORT: `${BASE_URL}/transport`,
    PLACES: `${BASE_URL}/places`,
    TRIPS: `${BASE_URL}/trips`,
    REVIEWS: `${BASE_URL}/reviews`,
    COMMUNITY: `${BASE_URL}/community`,
    CHAT: `${BASE_URL}/chat`,
    ADMIN: `${BASE_URL}/admin`,
    PROTECTED: [] as string[],

    isProtectedEndpoint(endpoint: string): boolean {
        return API_ENDPOINTS.PROTECTED.some((protectedEndpoint) => endpoint.startsWith(protectedEndpoint));
    },
    isAuthEndpoint(endpoint: string): boolean {
        return endpoint.startsWith(API_ENDPOINTS.AUTH.REGISTER) || endpoint.startsWith(API_ENDPOINTS.AUTH.LOGIN) || endpoint.startsWith(API_ENDPOINTS.AUTH.LOGOUT) || endpoint.startsWith(API_ENDPOINTS.AUTH.REFRESH);
    }
};

API_ENDPOINTS.PROTECTED = [
    API_ENDPOINTS.USERS.ME,
    API_ENDPOINTS.TRIPS,
    API_ENDPOINTS.REVIEWS,
    API_ENDPOINTS.COMMUNITY,
    API_ENDPOINTS.CHAT,
    API_ENDPOINTS.ADMIN
];