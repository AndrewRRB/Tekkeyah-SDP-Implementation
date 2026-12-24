package com.tekkeyah.service;

import com.tekkeyah.exception.PaymentFailedException;
import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.model.DTO.BeneficiaryOption;
import com.tekkeyah.model.DTO.DonationRequest;
import com.tekkeyah.model.DTO.DonationResponse;
import com.tekkeyah.model.DTO.LedgerStatsResponse;
import com.tekkeyah.model.DTO.TaxDocumentResponse;
import com.tekkeyah.model.DTO.UserResponse;
import com.tekkeyah.model.entity.BeneficiaryProfile;
import com.tekkeyah.model.entity.Donation;
import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.model.entity.DonorProfile;
import com.tekkeyah.model.entity.Fundraiser;
import com.tekkeyah.model.entity.MonetaryDonation;
import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.model.entity.Receipt;
import com.tekkeyah.model.entity.TaxDocument;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.model.enums.DonationType;
import com.tekkeyah.model.enums.PaymentMethod;
import com.tekkeyah.model.lookup.LookupType;
import com.tekkeyah.pattern.adapter.PaymentGateway;
import com.tekkeyah.pattern.facade.EventServiceFacade;
import com.tekkeyah.pattern.factory.DonationCreator;
import com.tekkeyah.pattern.factory.DonationPaymentCreator;
import com.tekkeyah.pattern.factory.PaymentCreator;
import com.tekkeyah.pattern.strategy.CardPayment;
import com.tekkeyah.pattern.strategy.PaymentStrategy;
import com.tekkeyah.repository.DonationRepository;
import com.tekkeyah.repository.DonorProfileRepository;
import com.tekkeyah.repository.TaxDocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * ============================================================================
 * PATTERN : FACADE
 * PART    : DonationServiceFacade, in the FACADE box of the diagram
 * ----------------------------------------------------------------------------
 * WHAT IT IS
 *   The one class DonationController talks to. Behind it: DonationType
 *   (picks the creator), the DonationCreator family (Factory Method),
 *   DonationPaymentCreator + PaymentMethod (Factory Method + Strategy),
 *   Donation as Observer subject, and Receipt / TaxDocument (Template Method).
 *
 * donate() - one transaction (SRS 2.5: Donation + Payment + Receipt)
 *   1. load the donor's User (its NotificationStrategy restored) and make
 *      sure it has a DonorProfile
 *   2. if type.requiresPayment: donationCheckout.checkout(amount,
 *      PaymentMethod.getStrategy()); a refused charge stops here (HTTP 402)
 *   3. creator = type.getCreator(request, payment); creator observer = User
 *   4. donor.donate(creator) -> makeDonation(): create, attach, process,
 *      generateReceipt; the profile links the donation and adds to the total
 *   5. optional beneficiary.receive(donation) and donation.giveTo(fundraiser);
 *      save. Both are looked up before step 2, so a wrong one costs nothing.
 *
 * DIFFERENCES FROM THE DIAGRAM'S NOTE (on purpose)
 *   - Payment is charged BEFORE the donation is processed. The note charges
 *     after makeDonation(), which already ran process() and issued the
 *     receipt, so a declined card would still leave a receipted donation.
 *   - The receipt is generated once, inside makeDonation(). The note also
 *     calls generateReceipt() again in step 4.
 *   - The total is updated by DonorProfile.donate(), not by the facade
 *     writing donor.totalDonated.
 *   - Donors and beneficiaries are passed as user ids: the controller has
 *     already checked them against the login token.
 * ============================================================================
 */
@Service
@Transactional
public class DonationServiceFacade {

    private final UserService users;
    private final DonorProfileRepository donors;
    private final DonationRepository donations;
    private final TaxDocumentRepository taxDocuments;
    private final PaymentCreator donationCheckout;
    private final PaymentGateway gateway;
    private final LookupTableService lookups;
    private final EventServiceFacade events;

    public DonationServiceFacade(UserService users,
                                 DonorProfileRepository donors,
                                 DonationRepository donations,
                                 TaxDocumentRepository taxDocuments,
                                 DonationPaymentCreator donationCheckout,
                                 PaymentGateway gateway,
                                 LookupTableService lookups,
                                 EventServiceFacade events) {
        this.users = users;
        this.donors = donors;
        this.donations = donations;
        this.taxDocuments = taxDocuments;
        this.donationCheckout = donationCheckout;
        this.gateway = gateway;
        this.lookups = lookups;
        this.events = events;
    }

    // ------------------------------- donate --------------------------------

    public DonationResponse donate(DonationType type, DonationRequest req) {
        Objects.requireNonNull(type, "type is required");
        if (req == null || req.donorId() == null) {
            throw new IllegalArgumentException("donorId is required");
        }
        lookups.requireAvailable(LookupType.DONATION_TYPE, type.name());
        User user = users.findUser(req.donorId());
        DonorProfile donor = donorProfileOf(user);
        BeneficiaryProfile beneficiary = beneficiaryOf(req.beneficiaryId());
        Fundraiser fundraiser = fundraiserOf(type, req.fundraiserId());

        DonationPayment payment = type.requiresPayment() ? charge(req) : null;

        DonationCreator creator = type.getCreator(req, payment);
        creator.setObserver(user);
        Donation donation = donor.donate(creator);
        if (beneficiary != null) {
            beneficiary.receive(donation);
        }
        if (fundraiser != null) {
            ((MonetaryDonation) donation).giveTo(fundraiser);
        }
        return DonationResponse.from(donations.save(donation));
    }

    // ------------------------------- history -------------------------------

    @Transactional(readOnly = true)
    public List<DonationResponse> getHistory(int donorUserId) {
        DonorProfile donor = users.findUser(donorUserId).getDonorProfile();
        if (donor == null) {
            return List.of();
        }
        return donations.findByDonorOrderByDonatedAtDesc(donor).stream()
                .map(DonationResponse::from)
                .toList();
    }

    /** The rendered receipt (Template Method generate()). */
    @Transactional(readOnly = true)
    public String getReceiptDocument(int donationId) {
        Donation d = donations.findById(donationId)
                .orElseThrow(() -> new ResourceNotFoundException("donation " + donationId + " not found"));
        Receipt r = d.getReceipt();
        if (r == null) {
            throw new ResourceNotFoundException("donation " + donationId + " has no receipt");
        }
        return r.generate();
    }

    /** Verified beneficiaries, the ones a donation can go to (their id is DonationRequest.beneficiaryId). */
    @Transactional(readOnly = true)
    public List<BeneficiaryOption> getBeneficiaries() {
        return users.getAllUsers().stream()
                .filter(UserResponse::verified)
                .map(u -> new BeneficiaryOption(u.id(), u.name()))
                .toList();
    }

    /** The public totals on the landing page. */
    @Transactional(readOnly = true)
    public LedgerStatsResponse getLedgerStats() {
        return new LedgerStatsResponse(donations.totalMoney(), donations.totalFoodKg(),
                donations.count(), donations.countVolunteers());
    }

    // ---------------------------- tax document -----------------------------

    public TaxDocumentResponse generateTaxDocument(int donorUserId, int year) {
        if (year < 2000 || year > LocalDateTime.now().getYear()) {
            throw new IllegalArgumentException("year must be between 2000 and the current year");
        }
        DonorProfile donor = users.findUser(donorUserId).getDonorProfile();
        if (donor == null) {
            throw new IllegalArgumentException("user " + donorUserId + " has never donated");
        }
        List<Receipt> receipts = donations.findByDonorAndDonatedAtBetweenOrderByDonatedAtAsc(
                        donor,
                        LocalDateTime.of(year, 1, 1, 0, 0),
                        LocalDateTime.of(year + 1, 1, 1, 0, 0).minusNanos(1))
                .stream()
                .map(Donation::getReceipt)
                .filter(Objects::nonNull)
                .toList();
        if (receipts.isEmpty()) {
            throw new ResourceNotFoundException("no donations in " + year);
        }
        return TaxDocumentResponse.from(taxDocuments.save(new TaxDocument(donor, year, receipts)));
    }

    // ------------------------------- helpers -------------------------------

    /** Becoming a donor happens on the first donation (UC05 + UC23). */
    private DonorProfile donorProfileOf(User user) {
        DonorProfile donor = user.becomeDonor();
        // A new profile must have an id before a donation can point at it.
        return donor.getDonorID() == 0 ? donors.save(donor) : donor;
    }

    private BeneficiaryProfile beneficiaryOf(Integer beneficiaryUserId) {
        if (beneficiaryUserId == null) {
            return null;
        }
        BeneficiaryProfile b = users.findUser(beneficiaryUserId).getBeneficiaryProfile();
        if (b == null) {
            throw new IllegalArgumentException("user " + beneficiaryUserId + " is not a beneficiary");
        }
        if (!b.isVerified()) {
            throw new IllegalStateException("this beneficiary has not been verified yet");
        }
        return b;
    }

    private Fundraiser fundraiserOf(DonationType type, Integer fundraiserId) {
        if (fundraiserId == null) {
            return null;
        }
        if (type != DonationType.MONETARY) {
            throw new IllegalArgumentException("only a monetary donation can go to a fundraiser");
        }
        return events.openFundraiser(fundraiserId);
    }

    private DonationPayment charge(DonationRequest req) {
        if (req.amount() == null || !(req.amount() > 0)) {
            throw new IllegalArgumentException("amount must be greater than 0");
        }
        PaymentMethod method = PaymentMethod.from(req.paymentMethod());
        lookups.requireAvailable(LookupType.PAYMENT_METHOD, method.name());
        PaymentStrategy strategy = method == PaymentMethod.CARD ? cardFrom(req) : method.getStrategy();
        Payment p = donationCheckout.checkout(req.amount(), strategy);
        p.setPaymentMethod(method); // this and the digits are saved when the transaction ends
        if (strategy instanceof CardPayment card) {
            p.setCardLastFour(card.getCardLastFour());
        }
        if (p.getStatus() != PaymentStatus.COMPLETED) {
            throw new PaymentFailedException();
        }
        return (DonationPayment) p;
    }

    private CardPayment cardFrom(DonationRequest req) {
        CardPayment card = new CardPayment(gateway);
        card.setCardToken(req.cardToken());
        card.setCardLastFour(req.cardLastFour());
        return card;
    }
}
