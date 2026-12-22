import { useEffect, useState } from 'react';
import { BadgeCheck, Users } from 'lucide-react';
import Badge from '../common/Badge';
import Button from '../common/Button';
import Card from '../common/Card';
import EmptyState from '../common/EmptyState';
import { adminService } from '../../services/adminService';

export default function BeneficiaryList({ version, isBusy, perform }) {
  const [people, setPeople] = useState(null); // null while loading
  const [error, setError] = useState(null);

  useEffect(() => {
    adminService
      .getBeneficiaries()
      .then((all) => {
        setPeople(all);
        setError(null);
      })
      .catch((err) => setError(err.message));
  }, [version]);

  if (error) {
    return (
      <p className="tk-admin-notice tk-admin-notice--error" role="alert">
        Could not load the beneficiaries: {error}
      </p>
    );
  }
  if (!people) return <p className="tk-admin-muted">Loading beneficiaries...</p>;

  return (
    <Card>
      <div className="tk-lookups__head">
        <h2 className="tk-lookups__title">Beneficiaries</h2>
        <span className="tk-admin-muted">{people.filter((p) => !p.verified).length} waiting for verification</span>
      </div>

      {people.length === 0 ? (
        <EmptyState
          icon={Users}
          title="No beneficiaries yet"
          description="People who sign up as a beneficiary will be listed here."
        />
      ) : (
        <div className="tk-admin-table-wrap">
          <table className="tk-admin-table">
            <thead>
              <tr>
                <th scope="col">Name</th>
                <th scope="col">Phone</th>
                <th scope="col">Needs</th>
                <th scope="col">Status</th>
                <th scope="col">
                  <span className="tk-admin-sr-only">Actions</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {people.map((p) => (
                <tr key={p.id}>
                  <td>
                    <strong>{p.name}</strong>
                    <span className="tk-admin-table__desc">{p.email}</span>
                  </td>
                  <td>{p.phone}</td>
                  <td>{p.needs.join(', ') || 'None listed'}</td>
                  <td>
                    <Badge size="sm" variant={p.verified ? 'success' : 'warning'}>
                      {p.verified ? 'Verified' : 'Not verified'}
                    </Badge>
                  </td>
                  <td className="tk-admin-table__actions">
                    {!p.verified && (
                      <Button
                        size="sm"
                        iconLeft={<BadgeCheck size={15} />}
                        disabled={isBusy}
                        aria-label={`Verify ${p.name}`}
                        onClick={() => perform(() => adminService.verifyBeneficiary(p.id))}
                      >
                        Verify
                      </Button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </Card>
  );
}
