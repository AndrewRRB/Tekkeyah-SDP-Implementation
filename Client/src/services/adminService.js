import { apiClient } from './api';

/**
 * Admin pages. Every change answers with the undo history:
 * { done: [newest first], undone: [next redo first] }
 */
export const adminService = {
  getLookupTypes() {
    return apiClient('/admin/lookup-types');
  },

  getLookups(type) {
    return apiClient(`/admin/lookups?type=${encodeURIComponent(type)}`);
  },

  /** details: the extra columns of that table, e.g. { governorate, latitude, longitude } */
  addLookup({ type, name, description, details }) {
    return apiClient('/admin/lookups', { method: 'POST', body: { type, name, description, details } });
  },

  updateLookup(id, { name, description }) {
    return apiClient(`/admin/lookups/${id}`, { method: 'PUT', body: { name, description } });
  },

  setLookupActive(id, active) {
    return apiClient(`/admin/lookups/${id}/${active ? 'activate' : 'deactivate'}`, { method: 'POST' });
  },

  deleteLookup(id) {
    return apiClient(`/admin/lookups/${id}`, { method: 'DELETE' });
  },

  getBeneficiaries() {
    return apiClient('/admin/beneficiaries');
  },

  verifyBeneficiary(id) {
    return apiClient(`/admin/beneficiaries/${id}/verify`, { method: 'POST' });
  },

  getHistory() {
    return apiClient('/admin/history');
  },

  undo() {
    return apiClient('/admin/undo', { method: 'POST' });
  },

  redo() {
    return apiClient('/admin/redo', { method: 'POST' });
  },
};
