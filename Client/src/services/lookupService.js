import { apiClient } from './api';

/** Active entries of one admin lookup table: [{ id, type, kind, name, description, details }]. No login needed. */
export const lookupService = {
  getActive: (type) => apiClient(`/lookups/${encodeURIComponent(type)}`),
};
