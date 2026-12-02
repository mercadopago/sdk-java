package com.mercadopago.client.order;

import lombok.Getter;
import lombok.Builder;

/** OrderTaxRequest fields for the Orders API. */
@Getter
@Builder
public class OrderTaxRequest {

  /** Payer fiscal condition. */
  private String payerCondition;

  /** Tax type. */
  private String type;

  /** Tax value as a decimal string. */
  private String value;
}
