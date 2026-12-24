import { useNavigate } from 'react-router-dom';
import { Calendar } from 'lucide-react';
import Card from '../common/Card';
import Badge from '../common/Badge';
import Button from '../common/Button';
import { EVENT_STATUS, formatDateTime, formatMoney, formatPrice, formatSeats } from '../../utils/event';
import './CampaignCard.css';

const percent = (part, whole) => (whole > 0 ? Math.min(100, Math.round((part / whole) * 100)) : 0);

/** One upcoming event: a fundraiser shows its money, any other event its seats. */
export default function CampaignCard({ event }) {
  const navigate = useNavigate();
  const isFundraiser = event.type === 'Fundraiser';
  const status = EVENT_STATUS[event.status];
  const registered = event.capacity - event.availableSeats;
  const progress = isFundraiser ? percent(event.amountRaised, event.fundTarget) : percent(registered, event.capacity);
  const openEvent = () => navigate(`/events/${event.id}`);

  return (
    <Card elevation="sm" padding="none" hover className="tk-campaign-card">
      <div className="tk-campaign-card__cover">
        <div className="tk-campaign-card__cover-tint" />
        <div className="tk-campaign-card__badges">
          <Badge size="sm">{event.type}</Badge>
          <Badge variant={status.variant} size="sm">
            {status.label}
          </Badge>
        </div>
      </div>

      <div className="tk-campaign-card__body">
        <div className="tk-campaign-card__meta">
          <div className="tk-campaign-card__meta-item">
            <Calendar size={14} aria-hidden="true" />
            <span>{formatDateTime(event.startDateTime)}</span>
          </div>
        </div>

        <h4 className="tk-campaign-card__title">{event.title}</h4>
        <p className="tk-campaign-card__desc">{event.description}</p>

        <div className="tk-campaign-card__stats-block">
          {isFundraiser ? (
            <div className="tk-campaign-card__sums">
              <span className="tk-campaign-card__raised">{formatMoney(event.amountRaised)}</span>
              <span className="tk-campaign-card__target">
                {event.fundTarget > 0 ? `of ${formatMoney(event.fundTarget)} target` : 'raised'}
              </span>
            </div>
          ) : (
            <div className="tk-campaign-card__capacity-row">
              <span className="tk-campaign-card__capacity-label">Seats taken</span>
              <span className="tk-campaign-card__capacity-val">
                {registered}/{event.capacity}
              </span>
            </div>
          )}
          <div className={`tk-campaign-card__progress-track ${isFundraiser ? '' : 'tk-campaign-card__progress-track--teal'}`}>
            <div
              className={`tk-campaign-card__progress-fill ${isFundraiser ? '' : 'tk-campaign-card__progress-fill--teal'}`}
              style={{ width: `${progress}%` }}
            />
          </div>
          <div className="tk-campaign-card__details-row">
            <span>{isFundraiser ? `${progress}% funded` : formatSeats(event)}</span>
            <span>{formatPrice(event.ticketPrice)}</span>
          </div>
        </div>

        <div className="tk-campaign-card__footer">
          <Button variant="outline" size="sm" onClick={openEvent}>
            Details
          </Button>
          {isFundraiser ? (
            <Button size="sm" onClick={() => navigate('/giving-hub', { state: { fundraiserId: event.id } })}>
              Donate Now
            </Button>
          ) : (
            <Button size="sm" onClick={openEvent}>
              Reserve a Seat
            </Button>
          )}
        </div>
      </div>
    </Card>
  );
}
