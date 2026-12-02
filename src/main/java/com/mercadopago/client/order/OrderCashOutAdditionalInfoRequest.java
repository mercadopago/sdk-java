package com.mercadopago.client.order;

import lombok.Getter;
import lombok.Builder;

/** OrderCashOutAdditionalInfoRequest fields for the Orders API. */
@Getter
@Builder
public class OrderCashOutAdditionalInfoRequest {

  /** Agency type. */
  private String agencyType;

  /** Bank service code. */
  private String bankServiceCode;

  /** External cashier identifier. */
  private Long externalCashierId;

  /** Whether the amount is fixed. */
  private Boolean fixedAmount;
}
