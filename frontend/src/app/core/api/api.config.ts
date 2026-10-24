

const BASE_URL = '/api/v1';

export const API_ENDPOINTS = {
    AUTH: {
        REGISTER: `${BASE_URL}/auth/register`,
        LOGIN: `${BASE_URL}/auth/login`,
        CURRENT_USER: `${BASE_URL}/auth/me`,
        LOGOUT: `${BASE_URL}/auth/logout`,
    },
    USERS: {
        ME: `${BASE_URL}/users/me`,
    }
};