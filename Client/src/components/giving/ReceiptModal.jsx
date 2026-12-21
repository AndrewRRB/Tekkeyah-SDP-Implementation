import { useState } from 'react';
import { Download, CheckCircle } from 'lucide-react';
import Modal from '../common/Modal';
import Badge from '../common/Badge';
import Button from '../common/Button';
import { donationService } from '../../services/donationService';
import { downloadText } from '../../utils/download';
import './ReceiptModal.css';

export default function ReceiptModal({ isOpen, onClose, receipt }) {
  const [isDownloading, setIsDownloading] = useState(false);
  const [downloadError, setDownloadError] = useState(null);

  if (!receipt) return null;

  // The server renders the receipt (Template Method); we save it as a file
  const handleDownload = async () => {
    setDownloadError(null);
    setIsDownloading(true);
    try {
      const text = await donationService.getReceiptDocument(receipt.id);
      downloadText(`${receipt.ref || `receipt-${receipt.id}`}.txt`, text);
    } catch (err) {
      setDownloadError(err.message);
    } finally {
      setIsDownloading(false);
    }
  };

  const displayDate = receipt.date || (receipt.timestamp ? new Date(receipt.timestamp).toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  }) : 'Today');

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title="Contribution Receipt"
      subtitle="Official verified receipt"
      maxWidth="480px"
    >
      <div className="tk-receipt-modal">
        {/* Verification Banner */}
        <div className="tk-receipt-modal__status-banner">
          <div className="tk-receipt-modal__icon">
            <CheckCircle size={22} />
          </div>
          <div className="tk-receipt-modal__status-text">
            <span className="tk-receipt-modal__status-title">Contribution Confirmed</span>
            <span className="tk-receipt-modal__status-sub">
              Tekkeyah Community Foundation
            </span>
          </div>
        </div>

        {/* Details Card */}
        <div className="tk-receipt-modal__table">
          <div className="tk-receipt-modal__row">
            <span className="tk-receipt-modal__label">Receipt Reference</span>
            <span className="tk-receipt-modal__value tk-receipt-modal__value--mono">
              {receipt.ref || receipt.receiptNumber}
            </span>
          </div>

          <div className="tk-receipt-modal__row">
            <span className="tk-receipt-modal__label">Date</span>
            <span className="tk-receipt-modal__value">{displayDate}</span>
          </div>

          <div className="tk-receipt-modal__row">
            <span className="tk-receipt-modal__label">Type</span>
            <Badge variant="default" size="sm">
              {receipt.type || receipt.donationType || 'Monetary'}
            </Badge>
          </div>

          <div className="tk-receipt-modal__row">
            <span className="tk-receipt-modal__label">Details</span>
            <span className="tk-receipt-modal__value">{receipt.description}</span>
          </div>

          <div className="tk-receipt-modal__row">
            <span className="tk-receipt-modal__label">Beneficiary</span>
            <span className="tk-receipt-modal__value">
              {receipt.beneficiary || 'General Community Relief Fund'}
            </span>
          </div>

          <div className="tk-receipt-modal__row">
            <span className="tk-receipt-modal__label">Payment Method</span>
            <span className="tk-receipt-modal__value">{receipt.paymentMethod}</span>
          </div>

          <div className="tk-receipt-modal__row tk-receipt-modal__row--highlight">
            <span className="tk-receipt-modal__label">Declared Value</span>
            <span className="tk-receipt-modal__val-highlight">
              ${(receipt.value || receipt.amount || 0).toLocaleString('en-US', { minimumFractionDigits: 2 })}
            </span>
          </div>
        </div>

        {downloadError && (
          <p className="tk-receipt-modal__error" role="alert">
            Could not download the receipt: {downloadError}
          </p>
        )}

        {/* Actions */}
        <div className="tk-receipt-modal__actions">
          <Button
            variant="light"
            size="md"
            iconLeft={<Download size={16} />}
            isLoading={isDownloading}
            onClick={handleDownload}
          >
            Download Receipt
          </Button>

          <Button
            variant="primary"
            size="md"
            onClick={onClose}
          >
            Done
          </Button>
        </div>
      </div>
    </Modal>
  );
}
