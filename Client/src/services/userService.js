import { apiClient } from './api';

/**
 * User endpoints (UserController). Every call that changes a user answers with the
 * whole user: { id, name, email, phone, channel, admin, volunteer, skills, totalHours,
 * donor, totalDonated, beneficiary, verified, needs }.
 * Users reach only their own record; admins reach every record.
 */
export const userService = {
  getUser: (id) => apiClient(`/users/${id}`),
  // role: 'volunteer' | 'donor' | 'beneficiary'
  addRole: (id, role) => apiClient(`/users/${id}/${role}`, { method: 'POST' }),
  updateSkills: (id, skills) => apiClient(`/users/${id}/volunteer/skills`, { method: 'PUT', body: { skills } }),
  addNeed: (id, need) => apiClient(`/users/${id}/beneficiary/needs`, { method: 'POST', body: { need } }),

  // Admins only
  getAllUsers: () => apiClient('/users'),
  // Sent through the channel that user chose
  sendMessage: (id, message) => apiClient(`/users/${id}/notify`, { method: 'POST', body: { message } }),
  deleteUser: (id) => apiClient(`/users/${id}`, { method: 'DELETE' }),
};
