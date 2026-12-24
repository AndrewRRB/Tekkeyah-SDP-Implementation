import { Banknote, CreditCard, Landmark } from 'lucide-react';

/** Mirrors the server's PaymentMethod enum (one PaymentStrategy each). */
export const PAYMENT_METHODS = [
  { value: 'CARD', title: 'Card', icon: CreditCard, description: 'Visa, Mastercard, Amex' },
  { value: 'CASH', title: 'Cash', icon: Banknote, description: 'Pay at a branch or on courier pickup' },
  { value: 'CHECK', title: 'Check', icon: Landmark, description: 'Hand it in at a branch' },
];
