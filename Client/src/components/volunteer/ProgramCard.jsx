import { useState } from 'react';
import { HandHeart, UserPlus, PackageCheck } from 'lucide-react';
import Card from '../common/Card';
import Badge from '../common/Badge';
import Button from '../common/Button';
import './ProgramCard.css';

/**
 * One program: its enrolled beneficiaries, a form to enroll another one and a
 * form to record a distribution (only enrolled beneficiaries can receive).
 * beneficiaries: the verified beneficiaries that can be enrolled, [{ userId, name }].
 * nameOf(userId): the name to show for a beneficiary.
 */
export default function ProgramCard({ program, beneficiaries = [], nameOf = (id) => `User #${id}`, onEnroll, onDistribute }) {
  const [beneficiaryId, setBeneficiaryId] = useState('');
  const [receiverId, setReceiverId] = useState('');
  const [resource, setResource] = useState('');
  const [quantity, setQuantity] = useState('1');
  const [busy, setBusy] = useState(null); // 'enroll' | 'distribute' | null

  const enrolled = program.beneficiaryUserIds || [];
  const receiver = receiverId || (enrolled[0] !== undefined ? String(enrolled[0]) : '');
  const canEnroll = beneficiaries.filter((b) => !enrolled.includes(b.userId));

  const handleEnroll = async (e) => {
    e.preventDefault();
    if (!beneficiaryId) return;
    setBusy('enroll');
    const ok = await onEnroll(program, Number(beneficiaryId));
    if (ok) setBeneficiaryId('');
    setBusy(null);
  };

  const handleDistribute = async (e) => {
    e.preventDefault();
    if (!receiver || !resource.trim()) return;
    setBusy('distribute');
    const ok = await onDistribute(program, {
      beneficiaryUserId: Number(receiver),
      resource: resource.trim(),
      quantity: Number(quantity),
    });
    if (ok) {
      setResource('');
      setQuantity('1');
    }
    setBusy(null);
  };

  return (
    <Card elevation="sm" padding="lg" className="tk-program-card">
      <div className="tk-program-card__top">
        <div className="tk-program-card__icon">
          <HandHeart size={20} />
        </div>
        <div>
          <h3 className="tk-vol-card__title">{program.name}</h3>
          <span className="tk-vol-table__muted">{enrolled.length} beneficiar{enrolled.length === 1 ? 'y' : 'ies'} enrolled</span>
        </div>
      </div>

      <div className="tk-vol-chips">
        {enrolled.length === 0
          ? <span className="tk-vol-table__muted">Nobody enrolled yet.</span>
          : enrolled.map((id) => <Badge key={id} variant="outline" size="sm">{nameOf(id)}</Badge>)}
      </div>

      <form className="tk-program-card__row" onSubmit={handleEnroll}>
        <select
          className="tk-vol-input"
          value={beneficiaryId}
          onChange={(e) => setBeneficiaryId(e.target.value)}
          disabled={canEnroll.length === 0}
          aria-label="Beneficiary to enroll"
        >
          <option value="">
            {canEnroll.length === 0 ? 'No one to add' : 'Choose beneficiary'}
          </option>
          {canEnroll.map((b) => <option key={b.userId} value={b.userId}>{b.name}</option>)}
        </select>
        <Button
          type="submit"
          variant="outline"
          size="sm"
          iconLeft={<UserPlus size={15} />}
          isLoading={busy === 'enroll'}
          disabled={!beneficiaryId}
        >
          Enroll
        </Button>
      </form>

      <form className="tk-program-card__distribute" onSubmit={handleDistribute}>
        <span className="tk-vol-field__label">Record a distribution</span>
        <div className="tk-program-card__row">
          <select
            className="tk-vol-input"
            value={receiver}
            onChange={(e) => setReceiverId(e.target.value)}
            disabled={enrolled.length === 0}
            aria-label="Beneficiary"
          >
            {enrolled.map((id) => <option key={id} value={id}>{nameOf(id)}</option>)}
          </select>
          <input
            className="tk-vol-input tk-program-card__qty"
            type="number"
            min="0.01"
            step="any"
            value={quantity}
            onChange={(e) => setQuantity(e.target.value)}
            aria-label="Quantity"
          />
        </div>
        <div className="tk-program-card__row">
          <input
            className="tk-vol-input"
            placeholder="Resource, e.g. Food parcel"
            value={resource}
            onChange={(e) => setResource(e.target.value)}
            disabled={enrolled.length === 0}
          />
          <Button
            type="submit"
            size="sm"
            iconLeft={<PackageCheck size={15} />}
            isLoading={busy === 'distribute'}
            disabled={enrolled.length === 0}
          >
            Record
          </Button>
        </div>
      </form>
    </Card>
  );
}
