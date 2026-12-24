import { ShieldCheck, ChevronRight, Clock } from 'lucide-react';
import Card from '../common/Card';
import Badge from '../common/Badge';
import './RoleCard.css';

const ROLE_LABELS = { DRIVER: 'Driver', COOK: 'Cook' };
const PERMISSION_LABELS = {
  VIEW_EVENTS: 'View events',
  DRIVE_VEHICLE: 'Drive vehicle',
  MANAGE_KITCHEN: 'Manage kitchen',
  MANAGE_DONATIONS: 'Manage donations',
};

/**
 * Shows the volunteer's role as the server builds it with the Decorator
 * pattern: the basic role, then one layer per role skill.
 */
export default function RoleCard({ volunteer }) {
  const layers = ['Volunteer', ...(volunteer.roles || []).map((r) => ROLE_LABELS[r] || r)];

  return (
    <Card elevation="sm" padding="lg" className="tk-role-card">
      <div className="tk-role-card__top">
        <div className="tk-role-card__icon">
          <ShieldCheck size={22} />
        </div>
        <div>
          <span className="tk-role-card__eyebrow">Your role</span>
          <h3 className="tk-role-card__title">{volunteer.roleTitle}</h3>
        </div>
      </div>

      <div className="tk-role-card__chain" aria-label="Role layers">
        {layers.map((layer, i) => (
          <span key={layer} className="tk-role-card__layer-wrap">
            {i > 0 && <ChevronRight size={14} className="tk-role-card__arrow" />}
            <Badge variant={i === 0 ? 'outline' : 'primary'} size="sm">{layer}</Badge>
          </span>
        ))}
      </div>
      <p className="tk-role-card__hint">
        Your role is built from your skills: Driving adds Driver and Cooking adds Cook.
      </p>

      <div className="tk-role-card__block">
        <span className="tk-role-card__label">Permissions</span>
        <div className="tk-role-card__badges">
          {(volunteer.permissions || []).map((p) => (
            <Badge key={p} variant="success" size="sm">{PERMISSION_LABELS[p] || p}</Badge>
          ))}
        </div>
      </div>

      <div className="tk-role-card__block">
        <span className="tk-role-card__label">Responsibilities</span>
        <ul className="tk-role-card__list">
          {(volunteer.responsibilities || []).map((r) => (
            <li key={r}>{r}</li>
          ))}
        </ul>
      </div>

      <div className="tk-role-card__hours">
        <Clock size={16} />
        <span>
          <strong>{Number(volunteer.totalHours || 0).toLocaleString('en-US', { maximumFractionDigits: 1 })}</strong>{' '}
          hours served
        </span>
      </div>
    </Card>
  );
}
