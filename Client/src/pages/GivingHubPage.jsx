import { useCallback, useEffect, useState } from 'react';
import { useLocation } from 'react-router-dom';
import Navbar from '../components/layout/Navbar';
import GivingHeader from '../components/giving/GivingHeader';
import ContributionWidget from '../components/giving/ContributionWidget';
import ReceiptsHistoryTable from '../components/giving/ReceiptsHistoryTable';
import ReceiptModal from '../components/giving/ReceiptModal';
import Footer from '../components/layout/Footer';
import Button from '../components/common/Button';
import { donationService } from '../services/donationService';
import { downloadText } from '../utils/download';
import './GivingHubPage.css';

const TYPE_BADGE_VARIANT = { Monetary: 'default', Meal: 'info', 'In-Kind': 'warning' };
const PAYMENT_METHOD_LABEL = { CardPayment: 'Credit / Debit Card', CashPayment: 'Cash Payment', CheckPayment: 'Check' };
const DELIVERY_LABEL = { Meal: 'Kitchen Drop-off', 'In-Kind': 'Physical Delivery' };

// Server DonationResponse -> row shape used by the table and the receipt modal.
const toReceiptRow = (donation) => ({
  id: donation.donationId,
  date: donation.timestamp
    ? new Date(donation.timestamp).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' })
    : '',
  ref: donation.receiptNumber,
  type: donation.donationType,
  typeBadgeVariant: TYPE_BADGE_VARIANT[donation.donationType] || 'default',
  description: donation.description,
  recipient: donation.beneficiary || donation.fundraiser,
  value: donation.amount,
  paymentMethod:
    PAYMENT_METHOD_LABEL[donation.paymentMethod] || DELIVERY_LABEL[donation.donationType] || 'Not recorded',
  status: donation.status || 'COMPLETED',
  statusVariant: 'success',
});

export default function GivingHubPage({ user }) {
  const { amount, fundraiserId } = useLocation().state ?? {}; // from the landing page or an event
  const [activeTab, setActiveTab] = useState('DONATE'); // 'DONATE' | 'HISTORY'
  const [receiptsList, setReceiptsList] = useState([]);
  const [isLoadingHistory, setIsLoadingHistory] = useState(true);
  const [historyError, setHistoryError] = useState(null);
  const [activeReceipt, setActiveReceipt] = useState(null);
  const [isReceiptModalOpen, setIsReceiptModalOpen] = useState(false);

  const [downloadError, setDownloadError] = useState(null);

  // Yearly tax document (generated and rendered by the server)
  const currentYear = new Date().getFullYear();
  const [taxYear, setTaxYear] = useState(currentYear);
  const [isGeneratingTax, setIsGeneratingTax] = useState(false);
  const [taxResult, setTaxResult] = useState(null);
  const [taxError, setTaxError] = useState(null);

  const handleGenerateTaxDocument = async () => {
    setTaxError(null);
    setTaxResult(null);
    setIsGeneratingTax(true);
    try {
      const doc = await donationService.generateTaxDocument(user.id, taxYear);
      downloadText(`tax-statement-${doc.year}.txt`, doc.document);
      setTaxResult(doc);
    } catch (err) {
      setTaxError(err.message);
    } finally {
      setIsGeneratingTax(false);
    }
  };

  // State is only set in the promise callbacks, after the request settles
  const fetchHistory = useCallback(
    () =>
      donationService
        .getDonationHistory(user.id)
        .then((donations) => {
          setReceiptsList(donations.map(toReceiptRow));
          setHistoryError(null);
        })
        .catch((err) => setHistoryError(err.message))
        .finally(() => setIsLoadingHistory(false)),
    [user.id],
  );

  useEffect(() => {
    fetchHistory();
  }, [fetchHistory]);

  const refreshHistory = () => {
    setIsLoadingHistory(true);
    return fetchHistory();
  };

  // Called with the saved donation returned by the server
  const handleReceiptGenerated = (savedDonation) => {
    const row = toReceiptRow(savedDonation);
    setReceiptsList((prev) => [row, ...prev]);
    setActiveReceipt(row);
    setIsReceiptModalOpen(true);
  };

  // The table's download icon: same server-rendered receipt as the modal's button
  const handleDownloadReceipt = async (receipt) => {
    setDownloadError(null);
    try {
      downloadText(`${receipt.ref}.txt`, await donationService.getReceiptDocument(receipt.id));
    } catch (err) {
      setDownloadError(err.message);
    }
  };

  const handleViewReceipt = (receipt) => {
    setActiveReceipt(receipt);
    setIsReceiptModalOpen(true);
  };

  return (
    <div className="tk-giving-hub-page">
      <Navbar user={user} />

      <main className="tk-giving-hub-main">
        <div className="tk-giving-hub-container">
          {/* Header with Make a Donation / History Tabs */}
          <GivingHeader
            activeTab={activeTab}
            onTabChange={setActiveTab}
            historyCount={receiptsList.length}
          />

          {/* Tab 1: Full-width clean donation form */}
          {activeTab === 'DONATE' && (
            <div className="tk-giving-hub-content tk-giving-hub-content--fade">
              <ContributionWidget
                userId={user.id}
                onReceiptGenerated={handleReceiptGenerated}
                initialAmount={amount}
                initialFundraiserId={fundraiserId}
              />
            </div>
          )}

          {/* Tab 2: Full-width donation history */}
          {activeTab === 'HISTORY' && (
            <div className="tk-giving-hub-content tk-giving-hub-content--fade">
              {historyError && (
                <p className="tk-giving-hub-error" role="alert">
                  Could not load your donations: {historyError}
                </p>
              )}
              <div className="tk-giving-hub-tax">
                <div className="tk-giving-hub-tax__text">
                  <span className="tk-giving-hub-tax__title">Annual Tax Statement</span>
                  <span className="tk-giving-hub-tax__desc">
                    One document listing every receipt for the year and the total deductible.
                  </span>
                </div>
                <div className="tk-giving-hub-tax__actions">
                  <select
                    className="tk-giving-hub-tax__select"
                    aria-label="Tax year"
                    value={taxYear}
                    onChange={(e) => setTaxYear(Number(e.target.value))}
                  >
                    {[0, 1, 2, 3, 4].map((back) => (
                      <option key={back} value={currentYear - back}>
                        {currentYear - back}
                      </option>
                    ))}
                  </select>
                  <Button variant="light" size="md" isLoading={isGeneratingTax} onClick={handleGenerateTaxDocument}>
                    Download Statement
                  </Button>
                </div>
              </div>
              {taxError && (
                <p className="tk-giving-hub-error" role="alert">
                  Could not create the tax statement: {taxError}
                </p>
              )}
              {taxResult && (
                <p className="tk-giving-hub-tax__result" role="status">
                  {taxResult.year}: {taxResult.receiptCount} receipts, total deductible $
                  {taxResult.totalDeductible.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                </p>
              )}
              {downloadError && (
                <p className="tk-giving-hub-error" role="alert">
                  Could not download the receipt: {downloadError}
                </p>
              )}
              <ReceiptsHistoryTable
                receipts={receiptsList}
                isLoading={isLoadingHistory}
                onRefresh={refreshHistory}
                onViewReceipt={handleViewReceipt}
                onDownloadReceipt={handleDownloadReceipt}
                onGoToDonate={() => setActiveTab('DONATE')}
              />
            </div>
          )}
        </div>
      </main>

      {/* Digital Receipt Modal */}
      <ReceiptModal
        isOpen={isReceiptModalOpen}
        onClose={() => setIsReceiptModalOpen(false)}
        receipt={activeReceipt}
      />

      <Footer />
    </div>
  );
}
