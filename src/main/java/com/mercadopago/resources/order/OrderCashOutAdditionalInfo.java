package com.mercadopago.resources.order;

import lombok.Getter;

/** OrderCashOutAdditionalInfo fields for the Orders API. */
@Getter
public class OrderCashOutAdditionalInfo {

  /** Agency type. */
  private String agencyType;

  /** Bank service code. */
  private String bankServiceCode;

  /** External cashier identifier. */
  private Long externalCashierId;

  /** Whether the amount is fixed. */
  private Boolean fixedAmount;
}
