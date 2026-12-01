package com.mercadopago.client.order;

import lombok.Builder;
import lombok.Getter;

/**
 * Request body for simulating the final status of a Point order created with test credentials.
 * Only {@code status} is required; the other fields apply to supported payment simulations.
 */
@Builder
@Getter
public class OrderEventRequest {

  /** Final order status to simulate (for example, {@code processed} or {@code failed}). */
  private String status;

  /** Status detail for a processed or failed payment. */
  private String statusDetail;

  /** Card brand or payment method to simulate for a processed or failed payment. */
  private String paymentMethodId;

  /** Type of payment method to simulate (for example, {@code credit_card}). */
  private String paymentMethodType;

  /** Number of installments when simulating a credit card payment. */
  private Integer installments;
}
