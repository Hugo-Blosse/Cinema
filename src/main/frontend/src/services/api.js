import axios from 'axios';

const api = axios.create({
    baseURL: '/api'
});

// Request interceptor for adding the bearer token
api.interceptors.request.use(
    (config) => {
        const token = localStorage.getItem('token');
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    (error) => {
        return Promise.reject(error);
    }
);

export const authService = {
    login: (username, password) => api.post('/users/login', { username, password }),
    register: (username, email, password) => api.post('/users/register', { username, email, password }),
    logout: () => {
        localStorage.removeItem('token');
        localStorage.removeItem('userId');
        localStorage.removeItem('role');
    }
};

export const movieService = {
    getAll: () => api.get('/movies'),
    getById: (id) => api.get(`/movies/${id}`),
    create: (movie) => api.post('/movies', movie),
    update: (id, movie) => api.put(`/movies/${id}`, movie),
    delete: (id) => api.delete(`/movies/${id}`)
};

export const screeningService = {
    getAll: () => api.get('/screenings'),
    getByMovieId: (movieId) => api.get(`/screenings/movie/${movieId}`),
    getById: (id) => api.get(`/screenings/${id}`),
    create: (screening) => api.post('/screenings', screening),
    update: (id, screening) => api.put(`/screenings/${id}`, screening),
    delete: (id) => api.delete(`/screenings/${id}`)
};

export const bookingService = {
    create: (userId, screeningId, seatIds) => 
        api.post(`/bookings?userId=${userId}&screeningId=${screeningId}`, seatIds),
    getBookedSeats: (screeningId) => api.get(`/bookings/screening/${screeningId}/booked-seats`),
    getUserBookings: (userId) => api.get(`/bookings/user/${userId}`),
    getAll: () => api.get('/bookings/all'),
    delete: (id) => api.delete(`/bookings/${id}`)
};

export const seatService = {
    getAll: () => api.get('/seats')
};

export default api;
