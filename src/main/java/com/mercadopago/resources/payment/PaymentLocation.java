package com.mercadopago.resources.payment;

import lombok.Getter;

/**
 * Resource with the state or province stored for a payment.
 *
 * @see PaymentPointOfInteraction#getLocation()
 */
@Getter
public class PaymentLocation {
  /** Country-prefixed state or province code (e.g. "AR-B", "MX-DIF"). */
  private String stateId;

  /** Whose location {@code stateId} refers to (e.g. "collector", "payer", "store", "shipment"). */
  private String source;
}
