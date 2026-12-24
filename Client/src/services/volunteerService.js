import { apiClient } from './api';
import {
  DEMO_VOLUNTEERS,
  DEMO_TASKS,
  DEMO_MATCHES,
  DEMO_SHIFTS,
  DEMO_PROGRAMS,
  DEMO_DISTRIBUTIONS,
} from '../data/volunteerPresets';

const SELECTED_VOLUNTEER_KEY = 'tekkeyah_volunteer_id';

let offline = false;

/**
 * Calls the API. If the server cannot be reached (network error), returns the
 * demo fallback instead, like the other services. Errors the server sends back
 * (for example "task has no free slots") are thrown so the page can show them.
 */
async function call(endpoint, options, fallback) {
  try {
    const data = await apiClient(endpoint, options);
    offline = false;
    return data;
  } catch (err) {
    if (err instanceof TypeError) {
      offline = true;
      return typeof fallback === 'function' ? fallback() : fallback;
    }
    throw err;
  }
}

const query = (params) => {
  const q = Object.entries(params)
    .filter(([, v]) => v !== undefined && v !== null && v !== '')
    .map(([k, v]) => `${k}=${encodeURIComponent(v)}`)
    .join('&');
  return q ? `?${q}` : '';
};

export const volunteerService = {
  /** True when the last call used demo data because the server was offline. */
  isOffline() {
    return offline;
  },

  getSelectedVolunteerId() {
    try {
      const raw = localStorage.getItem(SELECTED_VOLUNTEER_KEY);
      return raw ? Number(raw) : null;
    } catch {
      return null;
    }
  },

  setSelectedVolunteerId(id) {
    try {
      localStorage.setItem(SELECTED_VOLUNTEER_KEY, String(id));
    } catch {
      // Storage unavailable
    }
  },

  // ----------------------------- Volunteers -----------------------------

  async listVolunteers() {
    return call('/volunteers', undefined, DEMO_VOLUNTEERS);
  },

  async getVolunteer(userId) {
    return call(`/volunteers/${userId}`, undefined,
      () => DEMO_VOLUNTEERS.find((v) => v.userId === userId) || DEMO_VOLUNTEERS[0]);
  },

  async updateSkills(userId, skills) {
    return call(`/volunteers/${userId}/skills`, { method: 'PUT', body: { skills } },
      () => ({ volunteer: { ...DEMO_VOLUNTEERS[0], skills }, droppedTaskIds: [] }));
  },

  async setAvailability(userId, available) {
    return call(`/volunteers/${userId}/availability`, { method: 'PUT', body: { available } },
      () => ({ ...DEMO_VOLUNTEERS[0], available }));
  },

  async updatePreferences(userId, eventTypes) {
    return call(`/volunteers/${userId}/preferences`, { method: 'PUT', body: { eventTypes } },
      () => ({ ...DEMO_VOLUNTEERS[0], preferredEventTypes: eventTypes }));
  },

  async setLocation(userId, location) {
    return call(`/volunteers/${userId}/location`, { method: 'PUT', body: location },
      () => ({ ...DEMO_VOLUNTEERS[0], location }));
  },

  async getOpportunities(userId, maxKm) {
    return call(`/volunteers/${userId}/opportunities${query({ maxKm })}`, undefined,
      () => DEMO_TASKS.filter((t) => !t.assigneeUserIds.includes(userId)));
  },

  async getShifts(userId) {
    return call(`/volunteers/${userId}/shifts`, undefined,
      () => DEMO_SHIFTS.filter((s) => s.volunteerUserId === userId));
  },

  // ------------------------------- Tasks --------------------------------

  async listTasks(openOnly = false) {
    return call(`/tasks${query({ open: openOnly })}`, undefined, DEMO_TASKS);
  },

  async createTask(payload) {
    return call('/tasks', { method: 'POST', body: payload },
      () => ({ id: Date.now(), assigneeUserIds: [], completed: false, ...payload }));
  },

  async getEligible(taskId, order = 'preferred', maxKm) {
    return call(`/tasks/${taskId}/eligible${query({ order, maxKm })}`, undefined,
      () => DEMO_MATCHES[order] || DEMO_MATCHES.preferred);
  },

  async notifyVolunteers(taskId, order = 'preferred', maxKm) {
    return call(`/tasks/${taskId}/notify${query({ order, maxKm })}`, { method: 'POST' },
      () => DEMO_MATCHES[order] || DEMO_MATCHES.preferred);
  },

  async signUp(taskId, volunteerUserId, start, end) {
    return call(`/tasks/${taskId}/signups`, {
      method: 'POST',
      body: { volunteerUserId, start: start || null, end: end || null },
    }, () => ({ ...DEMO_SHIFTS[0], id: Date.now(), taskId, volunteerUserId }));
  },

  async leaveTask(taskId, volunteerUserId) {
    return call(`/tasks/${taskId}/signups/${volunteerUserId}`, { method: 'DELETE' },
      () => DEMO_TASKS.find((t) => t.id === taskId));
  },

  async completeTask(taskId) {
    return call(`/tasks/${taskId}/complete`, { method: 'POST' },
      () => ({ ...DEMO_TASKS.find((t) => t.id === taskId), completed: true }));
  },

  // ------------------------- Programs & distributions -------------------

  async listPrograms() {
    return call('/programs', undefined, DEMO_PROGRAMS);
  },

  async createProgram(name) {
    return call('/programs', { method: 'POST', body: { name } },
      () => ({ id: Date.now(), name, beneficiaryUserIds: [] }));
  },

  async enroll(programId, beneficiaryUserId) {
    return call(`/programs/${programId}/beneficiaries/${beneficiaryUserId}`, { method: 'POST' },
      () => ({ ...DEMO_PROGRAMS.find((p) => p.id === programId), beneficiaryUserIds: [beneficiaryUserId] }));
  },

  async distribute(programId, payload) {
    return call(`/programs/${programId}/distributions`, { method: 'POST', body: payload },
      () => ({ id: Date.now(), programId, distributedAt: new Date().toISOString(), ...payload }));
  },

  async getDistributionLog(beneficiaryUserId) {
    const endpoint = beneficiaryUserId
      ? `/distributions/beneficiary/${beneficiaryUserId}`
      : '/distributions';
    return call(endpoint, undefined, () => (beneficiaryUserId
      ? DEMO_DISTRIBUTIONS.filter((d) => d.beneficiaryUserId === Number(beneficiaryUserId))
      : DEMO_DISTRIBUTIONS));
  },
};
