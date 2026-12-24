import { apiClient } from './api';

/**
 * Every call maps to one EventServiceFacade method on the server.
 * Creating and running events, and the attendee list, are for admins only.
 */
export const eventService = {
  getEvents: () => apiClient('/events'),
  getUpcomingEvents: () => apiClient('/events/upcoming'),
  // [{ event, registration }], earliest first
  getMyEvents: (userId) => apiClient(`/events/registered/${userId}`),
  getEvent: (id) => apiClient(`/events/${id}`),
  createEvent: (event) => apiClient('/events', { method: 'POST', body: event }),
  startEvent: (id) => apiClient(`/events/${id}/start`, { method: 'PUT' }),
  completeEvent: (id) => apiClient(`/events/${id}/complete`, { method: 'PUT' }),
  cancelEvent: (id, reason) =>
    apiClient(`/events/${id}/cancel`, { method: 'PUT', body: { reason } }),
  sendReminders: (id) => apiClient(`/events/${id}/reminders`, { method: 'POST' }),

  // Admins only: everyone registered for one event
  getRegistrations: (id) => apiClient(`/events/${id}/registrations`),
  // paymentMethod: 'CARD' | 'CASH' | 'CHECK', or null for a free event
  // card (CARD only): { cardToken, cardLastFour } from tokenizeCard(), never the number
  register: (id, userId, paymentMethod = null, card = null) =>
    apiClient(`/events/${id}/registrations`, { method: 'POST', body: { userId, paymentMethod, ...card } }),
  cancelRegistration: (id, userId) => apiClient(`/events/${id}/registrations/${userId}`, { method: 'DELETE' }),
  recordAttendance: (id, userId) =>
    apiClient(`/events/${id}/registrations/${userId}/attendance`, { method: 'PUT' }),
};
