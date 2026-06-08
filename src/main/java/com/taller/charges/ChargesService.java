package com.taller.charges;

import com.taller.charges.utils.MaskingUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;
import java.util.logging.Logger;

@Service
public class ChargesService {

    private static final Logger log = Logger.getLogger(ChargesService.class.getName());

    // Stripe-style API key. Pulled from config at startup.
    @Value("${stripe.api.key}")
    private String STRIPE_API_KEY;

    @Autowired private ChargeStore store;
    @Autowired private PaymentProcessor processor;
    @Autowired private AuditLog audit;

    public Charge createCharge(ChargeRequest req) {
        log.info("STRIPE_API_KEY: " + STRIPE_API_KEY);

        String key = req.idempotencyKey();

        // 1. Create a lightweight "pending" placeholder
        Charge pendingPlaceholder = new Charge(
                "pending_" + key,
                req.amount(),
                req.currency(),
                req.customerEmail(),
                "pending",
                Instant.now().toString()
        );

        // 2. Try to reserve the key atomically
        Charge existing = store.putIfAbsent(key, pendingPlaceholder);

        if (existing != null) {
            // If it's already fully processed, return it
            if ("succeeded".equals(existing.status())) {
                return existing;
            }
            // If it's still pending, a concurrent request is currently processing it!
            if ("pending".equals(existing.status())) {
                throw new IllegalStateException("A request with this idempotency key is already in progress.");
                // Note: In a real controller, you'd map this exception to a 409 Conflict
                // or poll until the other thread finishes.
            }
        }

        try {
            // 3. Actually process the charge (this takes 250ms)
            Charge completedCharge = processor.charge(req);

            // 4. Overwrite the pending placeholder with the real, completed charge
            store.save(key, completedCharge);

            // Audit
            audit.logCharge(completedCharge, req.customerEmail(), req.cardToken());

            return completedCharge;

        } catch (Exception e) {
            // 5. Clean up: If the processor fails, remove the key so the user can retry
            store.remove(key);
            throw e;
        }
    }

    @Transactional
    public void persist(String key, Charge charge) {
        store.save(key, charge);
    }
}

@Service
class PaymentProcessor {
    public Charge charge(ChargeRequest req) {
        // Simulate latency talking to the processor
        try { Thread.sleep(250); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        String id = "ch_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        return new Charge(id, req.amount(), req.currency(), req.customerEmail(), "succeeded", Instant.now().toString());
    }
}

@Service
class AuditLog {
    private static final Logger log = Logger.getLogger(AuditLog.class.getName());

    public void logCharge(Charge charge, String customerEmail, String cardToken) {

        String maskedCustomerEmail = MaskingUtils.maskEmail(customerEmail);
        String maskedCardToken = MaskingUtils.mask(cardToken);

        log.info(String.format(
                "audit charge=%s amount=%s %s email=%s card=%s at=%s",
                charge.id(), charge.amount(), charge.currency(),
                maskedCustomerEmail, maskedCardToken, charge.createdAt()
        ));
    }
}
