import { useLedgerStats } from '../../hooks/useLedgerStats';
import './PublicLedgerBanner.css';

export default function PublicLedgerBanner() {
  const stats = useLedgerStats();
  const metrics = [
    [stats.totalFunds, 'TOTAL FUNDS RAISED'],
    [stats.foodKg, 'FOOD DONATED'],
    [stats.donations, 'DONATIONS RECORDED'],
    [stats.volunteers, 'VOLUNTEERS'],
  ];

  return (
    <section className="tk-ledger-bar-container">
      <div className="tk-ledger-bar">
        <div className="tk-ledger-bar__badge-label">
          <span className="tk-ledger-bar__dot" />
          <span className="tk-ledger-bar__title">LIVE PUBLIC LEDGER</span>
          <span className="tk-ledger-bar__desc">Counted from every donation on record:</span>
        </div>

        <div className="tk-ledger-bar__metrics">
          {metrics.map(([value, caption]) => (
            <div key={caption} className="tk-ledger-bar__metric">
              <span className="tk-ledger-bar__num">{value}</span>
              <span className="tk-ledger-bar__caption">{caption}</span>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
