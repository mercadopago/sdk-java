package com.mercadopago.client.payment;

import lombok.Builder;
import lombok.Getter;

/**
 * Request object with the state or province of the payment, used by sellers that must report it
 * for tax purposes. Optional; when sent, the API requires {@code stateId} and {@code source} and
 * validates both.
 */
@Getter
@Builder
public class PaymentLocationRequest {
  /** Country-prefixed state or province code (e.g. "AR-B", "MX-DIF"). */
  private final String stateId;

  /**
   * Whose location {@code stateId} refers to. Accepted values: {@code "collector"},
   * {@code "payer"}, {@code "store"} or {@code "shipment"}.
   */
  private final String source;
}
