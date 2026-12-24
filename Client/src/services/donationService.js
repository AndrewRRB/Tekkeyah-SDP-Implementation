import { apiClient } from './api';

/**
 * Every call hits the Spring backend; nothing is faked on failure.
 * Responses are the server's DonationResponse objects:
 * { donationId, receiptNumber, donationType, amount, description,
 *   paymentMethod, status, beneficiary, timestamp }
 * The server calls the donor "donorId"; the pages keep passing userId.
 */
export const donationService = {
  /**
   * paymentMethod: 'CARD' | 'CASH' | 'CHECK'
   * card (CARD only): { cardToken, cardLastFour } from tokenizeCard(), never the number.
   * fundraiserId: event id of an open fundraiser; the amount counts towards its target.
   */
  submitMonetaryDonation({ userId, amount, paymentMethod, card = null, beneficiaryId = null, fundraiserId = null }) {
    return apiClient('/donations/monetary', {
      method: 'POST',
      body: { donorId: userId, amount, paymentMethod, ...card, beneficiaryId, fundraiserId },
    });
  },

  submitMealDonation({ userId, name, mealWeight, mealCost, beneficiaryId = null }) {
    return apiClient('/donations/meal', {
      method: 'POST',
      body: { donorId: userId, mealName: name, mealWeight, mealCost, beneficiaryId },
    });
  },

  submitInKindDonation({ userId, items, estimatedValue, beneficiaryId = null }) {
    return apiClient('/donations/in-kind', {
      method: 'POST',
      body: { donorId: userId, items, estimatedValue, beneficiaryId },
    });
  },

  /**
   * All donations of one user, newest first.
   */
  getDonationHistory(userId) {
    return apiClient(`/donations/history?donorId=${encodeURIComponent(userId)}`);
  },

  /**
   * Verified beneficiaries a gift can be directed to: [{ userId, name }].
   * Sending no beneficiaryId means the general fund.
   */
  getBeneficiaries() {
    return apiClient('/donations/beneficiaries');
  },

  /**
   * The receipt of one donation as plain text (rendered by the server).
   */
  getReceiptDocument(donationId) {
    return apiClient(`/donations/${encodeURIComponent(donationId)}/receipt`, { responseType: 'text' });
  },

  /**
   * Issue the yearly tax document.
   * Returns { documentId, year, receiptCount, totalDeductible, issuedAt, document }.
   */
  generateTaxDocument(userId, year) {
    return apiClient('/donations/tax-documents', {
      method: 'POST',
      body: { donorId: userId, year },
    });
  },
};
