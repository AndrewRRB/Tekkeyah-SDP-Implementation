import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Sparkles } from 'lucide-react';
import Badge from '../common/Badge';
import EmptyState from '../common/EmptyState';
import CampaignCard from './CampaignCard';
import { eventService } from '../../services/eventService';
import './CampaignsSection.css';

const MAX_CARDS = 4; // one row; the events page has the rest

const FILTERS = [
  { id: 'ALL', label: 'All Initiatives' },
  { id: 'Fundraiser', label: 'Fundraisers' },
  { id: 'Outreach', label: 'Outreach Days' },
  { id: 'Workshop', label: 'Workshops' },
];

/** The next events, soonest first. */
export default function CampaignsSection() {
  const [events, setEvents] = useState(null); // null while loading
  const [error, setError] = useState(null);
  const [activeFilter, setActiveFilter] = useState('ALL');

  useEffect(() => {
    eventService
      .getUpcomingEvents()
      .then(setEvents)
      .catch((err) => setError(err.message));
  }, []);

  const visible = (events ?? [])
    .filter((event) => activeFilter === 'ALL' || event.type === activeFilter)
    .slice(0, MAX_CARDS);

  return (
    <section className="tk-campaigns-section" id="events">
      <div className="tk-campaigns-container">
        {/* Header */}
        <div className="tk-campaigns-header">
          <div>
            <div className="tk-campaigns-badge">
              <Badge variant="default" size="sm" icon={<Sparkles size={12} />}>
                DIRECT COMMUNITY ACTION
              </Badge>
            </div>
            <h2 className="tk-campaigns-title">Featured Campaigns & Local Outreaches</h2>
            <p className="tk-campaigns-subtitle">
              Give to a fundraiser or reserve a seat at one of our next events.
            </p>
          </div>

          {/* Filters */}
          <div className="tk-campaigns-filters" role="group" aria-label="Filter by event type">
            {FILTERS.map(({ id, label }) => (
              <button
                key={id}
                type="button"
                aria-pressed={activeFilter === id}
                className={`tk-campaigns-filter-btn ${activeFilter === id ? 'tk-campaigns-filter-btn--active' : ''}`}
                onClick={() => setActiveFilter(id)}
              >
                {label}
              </button>
            ))}
          </div>
        </div>

        {/* Content / Grid or Empty State */}
        {error && (
          <EmptyState title="Events could not be loaded" description="Please try again in a moment." />
        )}
        {events && visible.length === 0 && (
          <EmptyState title="Nothing planned yet" description="New events will appear here as soon as they are scheduled." />
        )}
        <div className="tk-campaigns-grid">
          {visible.map((event) => (
            <CampaignCard key={event.id} event={event} />
          ))}
        </div>

        <Link to="/events" className="tk-campaigns-all">
          See all community events <ArrowRight size={16} aria-hidden="true" />
        </Link>
      </div>
    </section>
  );
}
