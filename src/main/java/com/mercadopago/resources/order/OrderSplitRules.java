package com.mercadopago.resources.order;

import lombok.Getter;

/** OrderSplitRules fields for the Orders API. */
@Getter
public class OrderSplitRules {

  /** Allocation unit: fixed or percentage. */
  private String amountType;
}
