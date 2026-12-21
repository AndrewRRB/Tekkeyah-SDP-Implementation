import { apiClient } from './api';
import { authService } from './authService';

// The server only lets admins make these calls
const asCurrentUser = () => ({ 'X-User-Id': String(authService.getCurrentUser()?.id ?? '') });

/** Every call maps to one EventServiceFacade method on the server. */
export const eventService = {
  getEvents: () => apiClient('/events'),
  // [{ event, registration }], earliest first
  getMyEvents: (userId) => apiClient(`/events/registered/${userId}`),
  getEvent: (id) => apiClient(`/events/${id}`),
  createEvent: (event) => apiClient('/events', { method: 'POST', body: event, headers: asCurrentUser() }),
  // status: 'SCHEDULED' | 'ON_GOING' | 'COMPLETED' | 'CANCELLED'
  changeStatus: (id, status) =>
    apiClient(`/events/${id}/status`, { method: 'PUT', body: { status }, headers: asCurrentUser() }),
  sendReminders: (id) => apiClient(`/events/${id}/reminders`, { method: 'POST', headers: asCurrentUser() }),

  getRegistrations: (id) => apiClient(`/events/${id}/registrations`),
  // paymentMethod: 'CARD' | 'CASH' | 'CHECK', or null for a free event
  register: (id, userId, paymentMethod = null) =>
    apiClient(`/events/${id}/registrations`, { method: 'POST', body: { userId, paymentMethod } }),
  cancelRegistration: (id, userId) => apiClient(`/events/${id}/registrations/${userId}`, { method: 'DELETE' }),
  recordAttendance: (id, userId) =>
    apiClient(`/events/${id}/registrations/${userId}/attendance`, { method: 'PUT', headers: asCurrentUser() }),
};
