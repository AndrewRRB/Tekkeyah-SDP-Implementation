import { apiClient } from './api';

/** Public totals: { totalFunds, foodKg, donations, volunteers }. No login needed. */
export const ledgerService = {
  getStats: () => apiClient('/ledger/stats'),
};
