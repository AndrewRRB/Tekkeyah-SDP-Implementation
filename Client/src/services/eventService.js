import { apiClient } from './api';
import { authService } from './authService';

// The server only lets admins make these calls
const asCurrentUser = () => ({ 'X-User-Id': String(authService.getCurrentUser()?.id ?? '') });

/** Every call maps to one EventServiceFacade method on the server. */
export const eventService = {
  getEvents: () => apiClient('/events'),
  getUpcomingEvents: () => apiClient('/events/upcoming'),
  // [{ event, registration }], earliest first
  getMyEvents: (userId) => apiClient(`/events/registered/${userId}`),
  getEvent: (id) => apiClient(`/events/${id}`),
  createEvent: (event) => apiClient('/events', { method: 'POST', body: event, headers: asCurrentUser() }),
  startEvent: (id) => apiClient(`/events/${id}/start`, { method: 'PUT', headers: asCurrentUser() }),
  completeEvent: (id) => apiClient(`/events/${id}/complete`, { method: 'PUT', headers: asCurrentUser() }),
  cancelEvent: (id, reason) =>
    apiClient(`/events/${id}/cancel`, { method: 'PUT', body: { reason }, headers: asCurrentUser() }),
  sendReminders: (id) => apiClient(`/events/${id}/reminders`, { method: 'POST', headers: asCurrentUser() }),

  getRegistrations: (id) => apiClient(`/events/${id}/registrations`),
  // paymentMethod: 'CARD' | 'CASH' | 'CHECK', or null for a free event
  // card (CARD only): { cardToken, cardLastFour } from tokenizeCard(), never the number
  register: (id, userId, paymentMethod = null, card = null) =>
    apiClient(`/events/${id}/registrations`, { method: 'POST', body: { userId, paymentMethod, ...card } }),
  cancelRegistration: (id, userId) => apiClient(`/events/${id}/registrations/${userId}`, { method: 'DELETE' }),
  recordAttendance: (id, userId) =>
    apiClient(`/events/${id}/registrations/${userId}/attendance`, { method: 'PUT', headers: asCurrentUser() }),
};
