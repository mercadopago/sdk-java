package com.mercadopago.client.order;

import lombok.Builder;
import lombok.Getter;

/** Payer location configuration for a Split Payments 1:N order. */
@Getter
@Builder
public class OrderLocationRequest {

  /** Country-prefixed state, province, or administrative region code (for example, BR-SP). */
  private String stateId;
}
