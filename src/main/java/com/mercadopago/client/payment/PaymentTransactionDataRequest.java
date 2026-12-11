package com.mercadopago.client.payment;

import lombok.Builder;
import lombok.Getter;

/**
 * Request object containing transaction data associated with the point of interaction.
 * Carries subscription, recurring-payment, and credential-on-file details such as
 * sequence, billing period, and payment references.
 *
 * <p>{@code firstTimeUse} and {@code firstTransaction} are sent only when the integrator sets
 * them, either to {@code true} or to {@code false}. When left unset they are omitted from the
 * request; the SDK never infers them from other fields.
 */
@Getter
@Builder
public class PaymentTransactionDataRequest {
  /**
   * Whether this is the first use of the payment credential for a subscription. Legacy field,
   * replaced by {@code firstTransaction} in credential-on-file integrations. {@code null} means
   * not informed, and the field is not sent.
   */
  private Boolean firstTimeUse;
  /** Subscription sequence tracking the current and total number of payments. */
  private PaymentSubscriptionSequenceRequest subscriptionSequence;
  /** Unique identifier of the subscription this payment belongs to. */
  private String subscriptionId;
  /** Invoice period defining the billing cycle type and duration. */
  private PaymentInvoicePeriodRequest invoicePeriod;
  /** Reference to a previous payment in the subscription series. */
  private PaymentPaymentReferenceRequest paymentReference;
  /** Billing date for the current invoice period (e.g. "2023-01-15"). */
  private String billingDate;
  /** Legacy card-network transaction identifier within transaction data. */
  private String networkTransactionId;
  /** Card-network identifiers for this credential-on-file transaction. */
  private PaymentNetworkDataRequest networkData;
  /**
   * Whether this is the first transaction for a CREDENTIAL_ON_FILE payment. Replaces the legacy
   * {@code firstTimeUse} field in new integrations: {@code true} only on the transaction that
   * stores the card, {@code false} on every following charge. {@code null} means not informed,
   * and the field is not sent.
   */
  private Boolean firstTransaction;
  /**
   * Storage mode for the credential in a CREDENTIAL_ON_FILE flow.
   * Accepted values: {@code "store"} (storing a new credential) or
   * {@code "stored"} (using an already stored credential).
   */
  private String storage;
  /**
   * Indicates who initiated the transaction in a CREDENTIAL_ON_FILE flow.
   * Accepted values: {@code "customer"} or {@code "merchant"}.
   */
  private String transactionInitiator;
  /**
   * Reference to the stored credential used in a CREDENTIAL_ON_FILE flow.
   * Contains the identifier of the credential being referenced.
   */
  private PaymentReferenceRequest reference;

  /**
   * Returns {@code firstTimeUse} as a primitive, treating "not informed" as {@code false}.
   *
   * @return {@code true} only when {@code firstTimeUse} was set to {@code true}
   * @deprecated use {@link #getFirstTimeUse()}, which returns {@code null} when not informed.
   */
  @Deprecated
  public boolean isFirstTimeUse() {
    return Boolean.TRUE.equals(firstTimeUse);
  }

  /**
   * Returns {@code firstTransaction} as a primitive, treating "not informed" as {@code false}.
   *
   * @return {@code true} only when {@code firstTransaction} was set to {@code true}
   * @deprecated use {@link #getFirstTransaction()}, which returns {@code null} when not informed.
   */
  @Deprecated
  public boolean isFirstTransaction() {
    return Boolean.TRUE.equals(firstTransaction);
  }

  /**
   * Builder for {@link PaymentTransactionDataRequest}. The primitive overloads keep binary
   * compatibility with code compiled against versions where these fields were {@code boolean}.
   */
  public static class PaymentTransactionDataRequestBuilder {

    /**
     * Sets {@code first_time_use}. Pass {@code null} (or do not call) to omit it.
     *
     * @param firstTimeUse value to send, or {@code null} to omit
     * @return this builder
     */
    public PaymentTransactionDataRequestBuilder firstTimeUse(Boolean firstTimeUse) {
      this.firstTimeUse = firstTimeUse;
      return this;
    }

    /**
     * Sets {@code first_time_use}.
     *
     * @param firstTimeUse value to send
     * @return this builder
     */
    public PaymentTransactionDataRequestBuilder firstTimeUse(boolean firstTimeUse) {
      return firstTimeUse(Boolean.valueOf(firstTimeUse));
    }

    /**
     * Sets {@code first_transaction}. Pass {@code null} (or do not call) to omit it.
     *
     * @param firstTransaction value to send, or {@code null} to omit
     * @return this builder
     */
    public PaymentTransactionDataRequestBuilder firstTransaction(Boolean firstTransaction) {
      this.firstTransaction = firstTransaction;
      return this;
    }

    /**
     * Sets {@code first_transaction}.
     *
     * @param firstTransaction value to send
     * @return this builder
     */
    public PaymentTransactionDataRequestBuilder firstTransaction(boolean firstTransaction) {
      return firstTransaction(Boolean.valueOf(firstTransaction));
    }
  }
}
