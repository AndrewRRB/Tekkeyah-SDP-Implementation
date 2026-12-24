import { useEffect, useState } from 'react';
import { DollarSign, Utensils, Package, ArrowRight, ShieldCheck, CheckCircle2 } from 'lucide-react';
import Card from '../common/Card';
import Button from '../common/Button';
import { PAYMENT_METHODS } from '../../data/paymentMethods';
import { pickOption, useLookupOptions } from '../../hooks/useLookupOptions';
import { donationService } from '../../services/donationService';
import { eventService } from '../../services/eventService';
import { tokenizeCard, validateCard } from '../../utils/card';
import CardDetailsFields from './CardDetailsFields';
import './ContributionWidget.css';

// value: the server's DonationType
const PATHWAYS = [
  {
    value: 'MONETARY',
    title: 'Financial Gift',
    icon: DollarSign,
    description: 'Direct relief funding for community pantries and families.',
  },
  {
    value: 'MEAL',
    title: 'Hot Meals',
    icon: Utensils,
    description: 'Sponsor freshly prepared communal kitchen meal boxes.',
  },
  {
    value: 'IN_KIND',
    title: 'Supplies & Goods',
    icon: Package,
    description: 'Donate blankets, heaters, or food staples to depots.',
  },
];

const PRESET_AMOUNTS = [25, 50, 100, 250];

/** initialAmount and initialFundraiserId are set when another page sent the donor here. */
export default function ContributionWidget({ userId, onReceiptGenerated, initialAmount, initialFundraiserId }) {
  const pathways = useLookupOptions('DONATION_TYPE', PATHWAYS);
  const paymentMethods = useLookupOptions('PAYMENT_METHOD', PAYMENT_METHODS);
  const [chosenPathway, setPathway] = useState('MONETARY');
  const pathway = pickOption(pathways, chosenPathway)?.value; // undefined when none is active
  const [frequency, setFrequency] = useState('ONE_TIME'); // 'ONE_TIME' | 'MONTHLY'
  const [selectedAmount, setSelectedAmount] = useState(initialAmount ?? 100);
  const [customAmount, setCustomAmount] = useState('');
  const [isCustom, setIsCustom] = useState(false);
  // '' = general fund, 'fundraiser:<event id>' or 'beneficiary:<user id>'
  const [chosenRecipient, setRecipient] = useState(initialFundraiserId ? `fundraiser:${initialFundraiserId}` : '');
  const [beneficiaries, setBeneficiaries] = useState([]);
  const [fundraisers, setFundraisers] = useState([]);
  const [chosenMethod, setPaymentGateway] = useState('CARD');
  const paymentGateway = pickOption(paymentMethods, chosenMethod)?.value;
  const [card, setCard] = useState({ brand: 'VISA', holderName: '', number: '', expiry: '', cvv: '' });
  const [cardErrors, setCardErrors] = useState({});
  const [submitError, setSubmitError] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  // Meal state
  const [mealCount, setMealCount] = useState(50);
  const [mealWeight, setMealWeight] = useState('');
  const [kitchenDepot, setKitchenDepot] = useState('District 4 Kitchen');

  // In-Kind state
  const [inKindItem, setInKindItem] = useState('Thermal Blankets');
  const [inKindQty, setInKindQty] = useState(15);
  const [warehouseLocation, setWarehouseLocation] = useState('Central Warehouse Bay 4');

  // Only money can go to a fundraiser
  const recipient = pathway !== 'MONETARY' && chosenRecipient.startsWith('fundraiser:') ? '' : chosenRecipient;

  // Verified beneficiaries and open fundraisers; if a list can't load, only the general fund is offered
  useEffect(() => {
    let active = true;
    donationService
      .getBeneficiaries()
      .then((list) => active && setBeneficiaries(list || []))
      .catch(() => active && setBeneficiaries([]));
    eventService
      .getUpcomingEvents()
      .then((events) => active && setFundraisers(events.filter((event) => event.type === 'Fundraiser')))
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  const handleAmountClick = (amt) => {
    setIsCustom(false);
    setSelectedAmount(amt);
  };

  const handleCustomClick = () => {
    setIsCustom(true);
  };

  const handleCustomChange = (e) => {
    const val = e.target.value.replace(/[^0-9.]/g, '');
    setCustomAmount(val);
    setSelectedAmount(parseFloat(val) || 0);
  };

  const handleCardChange = (next) => {
    setCard(next);
    if (Object.keys(cardErrors).length) setCardErrors({});
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitError(null);
    const payingByCard = pathway === 'MONETARY' && paymentGateway === 'CARD';
    const weightKg = parseFloat(mealWeight);
    if (pathway === 'MEAL' && !(weightKg > 0)) {
      setSubmitError('Enter the total weight of the meals in kg.');
      return;
    }
    const [recipientKind, recipientId] = recipient.split(':');
    const target = recipientKind === 'beneficiary' ? Number(recipientId) : null;
    if (payingByCard) {
      const errors = validateCard(card);
      setCardErrors(errors);
      if (Object.keys(errors).length) return;
    }
    setIsSubmitting(true);

    try {
      let receipt;
      if (pathway === 'MONETARY') {
        const finalAmt = isCustom ? parseFloat(customAmount) || 0 : selectedAmount;
        receipt = await donationService.submitMonetaryDonation({
          userId,
          amount: finalAmt,
          paymentMethod: paymentGateway, // picks the PaymentStrategy on the server
          card: payingByCard ? tokenizeCard(card) : null,
          beneficiaryId: target,
          fundraiserId: recipientKind === 'fundraiser' ? Number(recipientId) : null,
        });
      } else if (pathway === 'MEAL') {
        receipt = await donationService.submitMealDonation({
          userId,
          name: `${mealCount} hot meals - ${kitchenDepot}`,
          mealWeight: weightKg,
          mealCost: mealCount * 7.5,
          beneficiaryId: target,
        });
      } else {
        receipt = await donationService.submitInKindDonation({
          userId,
          items: [`${inKindQty} x ${inKindItem} (${warehouseLocation})`],
          estimatedValue: inKindQty * 25,
          beneficiaryId: target,
        });
      }

      if (payingByCard) setCard((prev) => ({ brand: prev.brand, holderName: '', number: '', expiry: '', cvv: '' }));
      onReceiptGenerated?.(receipt);
    } catch (err) {
      setSubmitError(err.message);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <Card elevation="sm" padding="xl" className="tk-donate-card">
      <form onSubmit={handleSubmit} className="tk-donate-form">
        {/* Step 1: Donation Type Selector (Factory Pattern) */}
        <div className="tk-donate-section">
          <label className="tk-donate-section__label">
            1. Select What You Wish to Donate
          </label>
          <div className="tk-donate-pathway-cards">
            {pathways.map(({ value, title, icon: Icon, description }) => (
              <button
                key={value}
                type="button"
                aria-pressed={pathway === value}
                className={`tk-donate-pathway-card ${pathway === value ? 'tk-donate-pathway-card--active' : ''}`}
                onClick={() => setPathway(value)}
              >
                <span className="tk-donate-pathway-card__icon">
                  <Icon size={22} />
                </span>
                <span className="tk-donate-pathway-card__text">
                  <span className="tk-donate-pathway-card__title">{title}</span>
                  <span className="tk-donate-pathway-card__desc">{description}</span>
                </span>
              </button>
            ))}
            {pathways.length === 0 && <p>Donations are closed right now. Please check back soon.</p>}
          </div>
        </div>

        {/* Step 2: Specific Inputs Based on Selected Type */}
        {pathway === 'MONETARY' && (
          <div className="tk-donate-section">
            <label className="tk-donate-section__label">
              2. Donation Amount & Details
            </label>

            {/* Frequency Toggle */}
            <div className="tk-donate-freq-toggle">
              <button
                type="button"
                className={`tk-donate-freq-btn ${frequency === 'ONE_TIME' ? 'tk-donate-freq-btn--active' : ''}`}
                onClick={() => setFrequency('ONE_TIME')}
              >
                One-time Gift
              </button>
              <button
                type="button"
                className={`tk-donate-freq-btn ${frequency === 'MONTHLY' ? 'tk-donate-freq-btn--active' : ''}`}
                onClick={() => setFrequency('MONTHLY')}
              >
                Monthly Support
              </button>
            </div>

            {/* Amount Chips */}
            <div className="tk-donate-chips">
              {PRESET_AMOUNTS.map((amt) => (
                <button
                  key={amt}
                  type="button"
                  className={`tk-donate-chip ${!isCustom && selectedAmount === amt ? 'tk-donate-chip--active' : ''}`}
                  onClick={() => handleAmountClick(amt)}
                >
                  ${amt}
                </button>
              ))}
              <button
                type="button"
                className={`tk-donate-chip ${isCustom ? 'tk-donate-chip--active' : ''}`}
                onClick={handleCustomClick}
              >
                Custom
              </button>
            </div>

            {isCustom && (
              <div className="tk-donate-custom-input">
                <span className="tk-donate-custom-sign">$</span>
                <input
                  type="text"
                  placeholder="Enter amount (e.g. 150)"
                  value={customAmount}
                  onChange={handleCustomChange}
                  className="tk-donate-input"
                  autoFocus
                />
              </div>
            )}

            {/* Payment Strategy Selection */}
            <div className="tk-donate-field">
              <label className="tk-donate-field__label">Select Payment Method</label>
              <div className="tk-donate-payments">
                {paymentMethods.map(({ value, name, icon: Icon, description }) => (
                  <button
                    key={value}
                    type="button"
                    aria-pressed={paymentGateway === value}
                    className={`tk-donate-payment-card ${paymentGateway === value ? 'tk-donate-payment-card--active' : ''}`}
                    onClick={() => setPaymentGateway(value)}
                  >
                    <Icon size={20} />
                    <div>
                      <span className="tk-donate-payment-card__title">{name}</span>
                      <span className="tk-donate-payment-card__desc">{description}</span>
                    </div>
                  </button>
                ))}
                {paymentMethods.length === 0 && <p>No payment method is available right now.</p>}
              </div>
            </div>

            {paymentGateway === 'CARD' && (
              <CardDetailsFields value={card} onChange={handleCardChange} errors={cardErrors} />
            )}
          </div>
        )}

        {/* MEAL DONATION DETAILS */}
        {pathway === 'MEAL' && (
          <div className="tk-donate-section">
            <label className="tk-donate-section__label">
              2. Meal Sponsorship Details
            </label>

            <div className="tk-donate-field">
              <label className="tk-donate-field__label">Number of Hot Meals</label>
              <div className="tk-donate-chips">
                {[25, 50, 100, 250].map((cnt) => (
                  <button
                    key={cnt}
                    type="button"
                    className={`tk-donate-chip ${mealCount === cnt ? 'tk-donate-chip--active' : ''}`}
                    onClick={() => setMealCount(cnt)}
                  >
                    {cnt} Meals
                  </button>
                ))}
              </div>
            </div>

            <div className="tk-donate-field">
              <label className="tk-donate-field__label" htmlFor="tk-meal-weight">
                Total Food Weight (kg)
              </label>
              <input
                id="tk-meal-weight"
                type="number"
                min="0.1"
                step="0.1"
                inputMode="decimal"
                placeholder="e.g. 25"
                value={mealWeight}
                onChange={(e) => setMealWeight(e.target.value)}
                className="tk-donate-input tk-donate-input--plain"
                required
              />
            </div>

            <div className="tk-donate-field">
              <label className="tk-donate-field__label">Kitchen Location</label>
              <select
                className="tk-donate-select"
                value={kitchenDepot}
                onChange={(e) => setKitchenDepot(e.target.value)}
              >
                <option value="District 4 Kitchen">District 4 Kitchen</option>
                <option value="Old City Central Kitchen">Old City Central Kitchen</option>
                <option value="North Gate Regional Depot">North Gate Regional Depot</option>
              </select>
            </div>
          </div>
        )}

        {/* IN-KIND SUPPLIES DETAILS */}
        {pathway === 'IN_KIND' && (
          <div className="tk-donate-section">
            <label className="tk-donate-section__label">
              2. Supplies & Drop-off Details
            </label>

            <div className="tk-donate-field">
              <label className="tk-donate-field__label">Item Category</label>
              <select
                className="tk-donate-select"
                value={inKindItem}
                onChange={(e) => setInKindItem(e.target.value)}
              >
                <option value="Thermal Blankets">Thermal Blankets</option>
                <option value="Ceramic Space Heaters">Ceramic Space Heaters</option>
                <option value="Medical First Aid Kits">Medical First Aid Kits</option>
                <option value="Flour & Rice Sacks">Flour & Rice Sacks</option>
              </select>
            </div>

            <div className="tk-donate-field">
              <label className="tk-donate-field__label">Quantity</label>
              <div className="tk-donate-chips">
                {[5, 15, 30, 50].map((qty) => (
                  <button
                    key={qty}
                    type="button"
                    className={`tk-donate-chip ${inKindQty === qty ? 'tk-donate-chip--active' : ''}`}
                    onClick={() => setInKindQty(qty)}
                  >
                    {qty} Units
                  </button>
                ))}
              </div>
            </div>

            <div className="tk-donate-field">
              <label className="tk-donate-field__label">Warehouse Drop-off Location</label>
              <select
                className="tk-donate-select"
                value={warehouseLocation}
                onChange={(e) => setWarehouseLocation(e.target.value)}
              >
                <option value="Central Warehouse Bay 4">Central Warehouse Bay 4</option>
                <option value="North Gate Cold District Depot">North Gate Cold District Depot</option>
              </select>
            </div>
          </div>
        )}

        {/* Step 3: Recipient */}
        <div className="tk-donate-section">
          <label className="tk-donate-section__label" htmlFor="tk-recipient">
            3. Who Should Receive It
          </label>
          <select
            id="tk-recipient"
            className="tk-donate-select"
            value={recipient}
            onChange={(e) => setRecipient(e.target.value)}
          >
            <option value="">General Community Relief Fund</option>
            {pathway === 'MONETARY' && fundraisers.length > 0 && (
              <optgroup label="Fundraisers">
                {fundraisers.map((event) => (
                  <option key={event.id} value={`fundraiser:${event.id}`}>
                    {event.title}
                  </option>
                ))}
              </optgroup>
            )}
            {beneficiaries.length > 0 && (
              <optgroup label="Verified beneficiaries">
                {beneficiaries.map((b) => (
                  <option key={b.userId} value={`beneficiary:${b.userId}`}>
                    {b.name}
                  </option>
                ))}
              </optgroup>
            )}
          </select>
        </div>

        {/* Action Button & Badges */}
        <div className="tk-donate-submit-wrap">
          {submitError && (
            <p className="tk-donate-error" role="alert">
              {submitError}
            </p>
          )}
          <Button
            type="submit"
            variant="primary"
            size="lg"
            fullWidth
            isLoading={isSubmitting}
            disabled={!pathway || (pathway === 'MONETARY' && !paymentGateway)}
            iconRight={<ArrowRight size={18} />}
          >
            {pathway === 'MONETARY'
              ? `Confirm $${isCustom ? customAmount || 0 : selectedAmount} Donation`
              : pathway === 'MEAL'
              ? `Sponsor ${mealCount} Meals`
              : `Donate ${inKindQty} ${inKindItem}`}
          </Button>

          <div className="tk-donate-guarantees">
            <div className="tk-donate-guarantee">
              <ShieldCheck size={16} />
              <span>Instant Digital Receipt</span>
            </div>
            <div className="tk-donate-guarantee">
              <CheckCircle2 size={16} />
              <span>100% Direct Community Aid</span>
            </div>
          </div>
        </div>
      </form>
    </Card>
  );
}
