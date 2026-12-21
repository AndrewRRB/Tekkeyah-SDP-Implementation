package com.tekkeyah.pattern.facade;

import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.model.DTO.BeneficiaryOption;
import com.tekkeyah.model.DTO.DonationResponse;
import com.tekkeyah.model.DTO.InKindDonationRequest;
import com.tekkeyah.model.DTO.MealDonationRequest;
import com.tekkeyah.model.DTO.MonetaryDonationRequest;
import com.tekkeyah.model.DTO.TaxDocumentResponse;
import com.tekkeyah.model.entity.BeneficiaryProfile;
import com.tekkeyah.model.entity.Donation;
import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.model.entity.DonorProfile;
import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.Receipt;
import com.tekkeyah.model.entity.TaxDocument;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.model.enums.PaymentMethod;
import com.tekkeyah.pattern.factory.DonationCreator;
import com.tekkeyah.pattern.factory.DonationPaymentCreator;
import com.tekkeyah.pattern.factory.InKindDonationCreator;
import com.tekkeyah.pattern.factory.MealDonationCreator;
import com.tekkeyah.pattern.factory.MonetaryDonationCreator;
import com.tekkeyah.pattern.strategy.CardPayment;
import com.tekkeyah.pattern.strategy.CashPayment;
import com.tekkeyah.pattern.strategy.CheckPayment;
import com.tekkeyah.pattern.strategy.PaymentStrategy;
import com.tekkeyah.repository.BeneficiaryProfileRepository;
import com.tekkeyah.repository.DonationRepository;
import com.tekkeyah.repository.DonorProfileRepository;
import com.tekkeyah.repository.PaymentRepository;
import com.tekkeyah.repository.TaxDocumentRepository;
import com.tekkeyah.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * ============================================================================
 * PATTERN : FACADE (DonationServiceFacade in the FACADE box of the diagram)
 * ----------------------------------------------------------------------------
 * The one class DonationController talks to. Behind it: the DonationCreator
 * family (Factory Method), DonationPaymentCreator + PaymentStrategy, Donation
 * as an Observer subject, and Receipt / TaxDocument (Template Method).
 *
 * donate (one transaction: Donation + Payment + Receipt, SRS 2.5)
 *   1. load the donor's User (strategy restored) and its DonorProfile
 *      (created on the first donation)
 *   2. monetary only: charge first through DonationPaymentCreator; a refused
 *      charge stops here, so nothing is recorded
 *   3. donor.donate(creator) -> makeDonation(): create, attach the User,
 *      process, generateReceipt; the profile links it and updates the total
 *   4. optional beneficiary.receive(donation); save (receipt by cascade)
 * ============================================================================
 */
@Service
@Transactional
public class DonationServiceFacade {

    private final DonationRepository donationRepository;
    private final DonorProfileRepository donorProfileRepository;
    private final BeneficiaryProfileRepository beneficiaryProfileRepository;
    private final TaxDocumentRepository taxDocumentRepository;
    private final PaymentRepository paymentRepository;
    private final DonationPaymentCreator paymentCreator;
    private final UserService userService;

    public DonationServiceFacade(DonationRepository donationRepository,
                                 DonorProfileRepository donorProfileRepository,
                                 BeneficiaryProfileRepository beneficiaryProfileRepository,
                                 TaxDocumentRepository taxDocumentRepository,
                                 PaymentRepository paymentRepository,
                                 DonationPaymentCreator paymentCreator,
                                 UserService userService) {
        this.donationRepository = donationRepository;
        this.donorProfileRepository = donorProfileRepository;
        this.beneficiaryProfileRepository = beneficiaryProfileRepository;
        this.taxDocumentRepository = taxDocumentRepository;
        this.paymentRepository = paymentRepository;
        this.paymentCreator = paymentCreator;
        this.userService = userService;
    }

    // ------------------------------ DONATE ----------------------------------

    public DonationResponse donateMoney(MonetaryDonationRequest req) {
        requireBody(req);
        requirePositive(req.amount(), "amount");
        PaymentMethod method = (req.paymentMethod() != null) ? req.paymentMethod() : PaymentMethod.CARD;
        User donorUser = userService.loadUser(requireUserId(req.userId()));
        BeneficiaryProfile beneficiary = beneficiaryOf(req.beneficiaryId());

        Payment payment = paymentCreator.createPayment();   // factory method -> DonationPayment
        payment.setAmount(req.amount());
        payment.setMethod(strategyFor(method));             // strategy
        payment.attach(donorUser);                          // observer
        if (!payment.process()) {
            throw new IllegalArgumentException("payment was not completed");
        }
        DonationPayment saved = (DonationPayment) paymentRepository.save(payment);

        return record(new MonetaryDonationCreator(req.amount(), saved), donorUser, beneficiary, method.name());
    }

    public DonationResponse donateMeal(MealDonationRequest req) {
        requireBody(req);
        if (req.name() == null || req.name().isBlank()) {
            throw new IllegalArgumentException("meal name must not be blank");
        }
        requirePositive(req.mealCost(), "mealCost");
        requirePositive(req.mealWeight(), "mealWeight");
        User donorUser = userService.loadUser(requireUserId(req.userId()));
        BeneficiaryProfile beneficiary = beneficiaryOf(req.beneficiaryId());
        return record(new MealDonationCreator(req.name().trim(), req.mealWeight(), req.mealCost()),
                donorUser, beneficiary, null);
    }

    public DonationResponse donateInKind(InKindDonationRequest req) {
        requireBody(req);
        String[] items = (req.items() == null) ? new String[0] : req.items().stream()
                .filter(i -> i != null && !i.isBlank())
                .map(String::trim)
                .toArray(String[]::new);
        if (items.length == 0) {
            throw new IllegalArgumentException("at least one item is required");
        }
        if (req.estimatedValue() < 0) {
            throw new IllegalArgumentException("estimatedValue must be >= 0");
        }
        User donorUser = userService.loadUser(requireUserId(req.userId()));
        BeneficiaryProfile beneficiary = beneficiaryOf(req.beneficiaryId());
        return record(new InKindDonationCreator(items, req.estimatedValue()), donorUser, beneficiary, null);
    }

    // ------------------------------- READ -----------------------------------

    @Transactional(readOnly = true)
    public List<DonationResponse> getHistory(int userId) {
        userService.loadUser(userId); // 404 for an unknown user instead of an empty list
        return donationRepository.findAllByDonorUserId(userId).stream()
                .map(d -> DonationResponse.from(d, userId, null))
                .toList();
    }

    @Transactional(readOnly = true)
    public DonationResponse getDonation(int donationId) {
        Donation d = find(donationId);
        int userId = (d.getDonor() != null) ? d.getDonor().getUser().getUserID() : 0;
        return DonationResponse.from(d, userId, null);
    }

    /** The rendered receipt (Template Method: Receipt.generate()). */
    @Transactional(readOnly = true)
    public String getReceiptDocument(int donationId) {
        Receipt r = find(donationId).getReceipt();
        if (r == null) {
            throw new ResourceNotFoundException("donation " + donationId + " has no receipt");
        }
        return r.generate();
    }

    /** Who a donor can direct a gift to (id + name only). */
    @Transactional(readOnly = true)
    public List<BeneficiaryOption> getBeneficiaries() {
        return beneficiaryProfileRepository.findAll().stream()
                .map(b -> new BeneficiaryOption(b.getUser().getUserID(), b.getUser().getName()))
                .toList();
    }

    // ---------------------------- TAX DOCUMENT ------------------------------

    public TaxDocumentResponse generateTaxDocument(Integer userId, Integer year) {
        if (year == null || year < 2000 || year > LocalDateTime.now().getYear()) {
            throw new IllegalArgumentException("year must be between 2000 and the current year");
        }
        User user = userService.loadUser(requireUserId(userId));
        DonorProfile donor = user.getDonorProfile();
        if (donor == null) {
            throw new IllegalArgumentException("user " + userId + " has never donated");
        }
        List<Receipt> receipts = donationRepository.findByDonorUserIdBetween(
                        user.getUserID(),
                        LocalDateTime.of(year, 1, 1, 0, 0),
                        LocalDateTime.of(year + 1, 1, 1, 0, 0))
                .stream()
                .map(Donation::getReceipt)
                .filter(Objects::nonNull)
                .toList();
        if (receipts.isEmpty()) {
            throw new ResourceNotFoundException("no donations in " + year);
        }
        return TaxDocumentResponse.from(taxDocumentRepository.save(new TaxDocument(donor, year, receipts)));
    }

    // ------------------------------ helpers ---------------------------------

    /** Factory makes + processes the donation via the donor profile; then persist. */
    private DonationResponse record(DonationCreator creator, User donorUser,
                                    BeneficiaryProfile beneficiary, String paymentMethod) {
        DonorProfile donor = donorProfileOf(donorUser);
        creator.setObserver(donorUser);
        Donation donation = donor.donate(creator);
        if (beneficiary != null) {
            beneficiary.receive(donation);
        }
        Donation saved = donationRepository.saveAndFlush(donation); // receipt saved by cascade
        return DonationResponse.from(saved, donorUser.getUserID(), paymentMethod);
    }

    /** Any user can donate; the donor role profile is created on their first donation. */
    private DonorProfile donorProfileOf(User user) {
        DonorProfile existing = user.getDonorProfile();
        return (existing != null) ? existing : donorProfileRepository.save(user.becomeDonor());
    }

    /** beneficiaryId is the beneficiary's user id; null means the general fund. */
    private BeneficiaryProfile beneficiaryOf(Integer beneficiaryId) {
        if (beneficiaryId == null) {
            return null;
        }
        BeneficiaryProfile b = userService.loadUser(beneficiaryId).getBeneficiaryProfile();
        if (b == null) {
            throw new IllegalArgumentException("user " + beneficiaryId + " is not a beneficiary");
        }
        return b;
    }

    private Donation find(int donationId) {
        return donationRepository.findById(donationId)
                .orElseThrow(() -> new ResourceNotFoundException("donation " + donationId + " not found"));
    }

    private PaymentStrategy strategyFor(PaymentMethod method) {
        return switch (method) {
            case CARD -> new CardPayment();
            case CASH -> new CashPayment();
            case CHECK -> new CheckPayment();
        };
    }

    private static void requireBody(Object req) {
        if (req == null) {
            throw new IllegalArgumentException("request body is required");
        }
    }

    private static int requireUserId(Integer userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId is required");
        }
        return userId;
    }

    private static void requirePositive(double value, String field) {
        if (!(value > 0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(field + " must be greater than 0");
        }
    }
}
