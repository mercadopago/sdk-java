package com.mercadopago.example.apis.payment;

import com.mercadopago.MercadoPagoConfig;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.payment.PaymentCreateRequest;
import com.mercadopago.client.payment.PaymentInvoicePeriodRequest;
import com.mercadopago.client.payment.PaymentNetworkDataRequest;
import com.mercadopago.client.payment.PaymentPayerRequest;
import com.mercadopago.client.payment.PaymentPointOfInteractionRequest;
import com.mercadopago.client.payment.PaymentReferenceRequest;
import com.mercadopago.client.payment.PaymentSubscriptionSequenceRequest;
import com.mercadopago.client.payment.PaymentTransactionDataRequest;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.payment.Payment;
import com.mercadopago.resources.payment.PaymentGatewayReference;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mercado Pago Create Payment — Credential on file (CoF) with the Payments API.
 *
 * <p>Demonstrates the three CREDENTIAL_ON_FILE scenarios:
 * <ol>
 *   <li>{@link #createCustomerInitiatedPayment} — CIT that stores the card
 *       ({@code first_transaction: true}, {@code storage: store}).</li>
 *   <li>{@link #createRecurringMerchantInitiatedPayment} — scheduled MIT of a subscription
 *       ({@code sub_type: recurring}).</li>
 *   <li>{@link #createUnscheduledMerchantInitiatedPayment} — MIT without a fixed schedule
 *       ({@code sub_type: unscheduled}).</li>
 * </ol>
 *
 * <p>Every request sends {@code X-Expand-Response-Nodes: gateway.reference}, so the response
 * returns the card-network identifiers in {@code expanded.gateway.reference}. Persist them after
 * the CIT and resend them in {@code transaction_data.network_data} on every following MIT.
 * {@code network_transaction_link_id} is returned only for Mastercard.
 *
 * <p>{@code first_transaction} is required on every CoF charge: {@code true} only on the
 * transaction that stores the card and {@code false} on every following charge. The SDK always
 * sends it for CoF requests and omits the legacy {@code first_time_use}.
 *
 * <p>Prerequisites: a customer ({@code CUSTOMER_ID}) and a card token generated for each charge.
 *
 * @see <a href="https://www.mercadopago.com/developers/en/docs/automatic-payments/overview">
 *     Automatic Payments Documentation</a>
 */
public class CreatePaymentWithCredentialOnFile {

    private static final String EXPAND_RESPONSE_NODES_HEADER = "X-Expand-Response-Nodes";

    /**
     * Request options that expand {@code gateway.reference} and carry an idempotency key.
     * Persist the key with your charge so a retry reuses it.
     */
    private static MPRequestOptions requestOptions() {
        Map<String, String> headers = new HashMap<>();
        headers.put(EXPAND_RESPONSE_NODES_HEADER, "gateway.reference");
        headers.put("X-Idempotency-Key", UUID.randomUUID().toString());
        return MPRequestOptions.builder().customHeaders(headers).build();
    }

    private static PaymentCreateRequest paymentRequest(
            String cardToken, String customerId, PaymentPointOfInteractionRequest pointOfInteraction) {
        return PaymentCreateRequest.builder()
                .transactionAmount(new BigDecimal("100.00"))
                .description("Credential on file charge")
                .paymentMethodId("master")
                .token(cardToken)
                .installments(1)
                .payer(PaymentPayerRequest.builder().type("customer").id(customerId).build())
                .pointOfInteraction(pointOfInteraction)
                .build();
    }

    /**
     * Step 1 — CIT that stores the card. The customer is present and enters the security code.
     */
    public static Payment createCustomerInitiatedPayment(String cardToken, String customerId)
            throws MPException, MPApiException {
        PaymentTransactionDataRequest transactionData = PaymentTransactionDataRequest.builder()
                .firstTransaction(true)
                .storage("store")
                .transactionInitiator("customer")
                .subscriptionId("{{SUBSCRIPTION_ID}}")
                .subscriptionSequence(PaymentSubscriptionSequenceRequest.builder().number(1).total(12).build())
                .invoicePeriod(PaymentInvoicePeriodRequest.builder().period(1).type("monthly").build())
                .billingDate("2026-01-25")
                .build();

        PaymentPointOfInteractionRequest pointOfInteraction = PaymentPointOfInteractionRequest.builder()
                .type("CREDENTIAL_ON_FILE")
                .subType("recurring")
                .transactionData(transactionData)
                // Optional: sellers that must report the state or province for tax purposes can add
                // .location(PaymentLocationRequest.builder().stateId("AR-B").source("collector").build())
                .build();

        return new PaymentClient().create(
                paymentRequest(cardToken, customerId, pointOfInteraction), requestOptions());
    }

    /**
     * Step 2a — Recurring MIT. Resends the identifiers returned by the CIT of step 1.
     */
    public static Payment createRecurringMerchantInitiatedPayment(
            String cardToken, String customerId, String firstPaymentId, PaymentGatewayReference cit)
            throws MPException, MPApiException {
        PaymentTransactionDataRequest transactionData = PaymentTransactionDataRequest.builder()
                .firstTransaction(false)
                .storage("stored")
                .transactionInitiator("merchant")
                .networkData(networkData(cit))
                .reference(PaymentReferenceRequest.builder().id(firstPaymentId).build())
                .subscriptionId("{{SUBSCRIPTION_ID}}")
                .subscriptionSequence(PaymentSubscriptionSequenceRequest.builder().number(2).total(12).build())
                .invoicePeriod(PaymentInvoicePeriodRequest.builder().period(1).type("monthly").build())
                .billingDate("2026-02-25")
                .build();

        PaymentPointOfInteractionRequest pointOfInteraction = PaymentPointOfInteractionRequest.builder()
                .type("CREDENTIAL_ON_FILE")
                .subType("recurring")
                .transactionData(transactionData)
                .build();

        return new PaymentClient().create(
                paymentRequest(cardToken, customerId, pointOfInteraction), requestOptions());
    }

    /**
     * Step 2b — Unscheduled MIT (for example, a usage-based top-up). No subscription fields.
     */
    public static Payment createUnscheduledMerchantInitiatedPayment(
            String cardToken, String customerId, String firstPaymentId, PaymentGatewayReference cit)
            throws MPException, MPApiException {
        PaymentTransactionDataRequest transactionData = PaymentTransactionDataRequest.builder()
                .firstTransaction(false)
                .storage("stored")
                .transactionInitiator("merchant")
                .networkData(networkData(cit))
                .reference(PaymentReferenceRequest.builder().id(firstPaymentId).build())
                .build();

        PaymentPointOfInteractionRequest pointOfInteraction = PaymentPointOfInteractionRequest.builder()
                .type("CREDENTIAL_ON_FILE")
                .subType("unscheduled")
                .transactionData(transactionData)
                .build();

        return new PaymentClient().create(
                paymentRequest(cardToken, customerId, pointOfInteraction), requestOptions());
    }

    /**
     * Maps the flat identifiers of {@code expanded.gateway.reference} to the request
     * {@code network_data}. The link id is {@code null} for networks other than Mastercard and is
     * then omitted from the request.
     */
    private static PaymentNetworkDataRequest networkData(PaymentGatewayReference reference) {
        return PaymentNetworkDataRequest.builder()
                .transactionId(reference.getNetworkTransactionId())
                .transactionLinkId(reference.getNetworkTransactionLinkId())
                .build();
    }

    private static PaymentGatewayReference gatewayReference(Payment payment) {
        if (payment.getExpanded() == null || payment.getExpanded().getGateway() == null) {
            return null;
        }
        return payment.getExpanded().getGateway().getReference();
    }

    public static void main(String[] args) {
        MercadoPagoConfig.setAccessToken("{{ACCESS_TOKEN}}");
        String customerId = "{{CUSTOMER_ID}}";

        try {
            Payment cit = createCustomerInitiatedPayment("{{CARD_TOKEN_WITH_CVV}}", customerId);
            PaymentGatewayReference reference = gatewayReference(cit);
            if (reference == null) {
                System.out.println("expanded.gateway.reference not returned; check the expand header");
                return;
            }
            // Persist these values with the stored card; every following MIT must resend them.
            System.out.println("payment id: " + cit.getId());
            System.out.println("network_transaction_id: " + reference.getNetworkTransactionId());
            System.out.println("network_transaction_link_id: " + reference.getNetworkTransactionLinkId());

            String firstPaymentId = String.valueOf(cit.getId());
            Payment recurring = createRecurringMerchantInitiatedPayment(
                    "{{CARD_TOKEN}}", customerId, firstPaymentId, reference);
            System.out.println("recurring MIT: " + recurring.getId() + " " + recurring.getStatus());

            Payment unscheduled = createUnscheduledMerchantInitiatedPayment(
                    "{{CARD_TOKEN}}", customerId, firstPaymentId, reference);
            System.out.println("unscheduled MIT: " + unscheduled.getId() + " " + unscheduled.getStatus());
        } catch (MPApiException ex) {
            System.out.printf(
                    "MercadoPago Error. Status: %s, Content: %s%n",
                    ex.getApiResponse().getStatusCode(), ex.getApiResponse().getContent());
        } catch (MPException ex) {
            ex.printStackTrace();
        }
    }
}
