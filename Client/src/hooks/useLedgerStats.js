import { useEffect, useState } from 'react';
import { ledgerService } from '../services/ledgerService';

const format = (value) => value.toLocaleString('en-US', { maximumFractionDigits: 0 });
const NO_DATA = '-';

/** The public totals as text, or "-" until they are loaded (or when the server can't be reached). */
export function useLedgerStats() {
  const [stats, setStats] = useState(null);

  useEffect(() => {
    ledgerService.getStats().then(setStats).catch(() => {});
  }, []);

  return {
    totalFunds: stats ? `$${format(stats.totalFunds)}` : NO_DATA,
    foodKg: stats ? `${format(stats.foodKg)} kg` : NO_DATA,
    donations: stats ? format(stats.donations) : NO_DATA,
    volunteers: stats ? format(stats.volunteers) : NO_DATA,
  };
}
