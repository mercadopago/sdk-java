package com.mercadopago.client.order;

import lombok.Getter;
import lombok.Builder;

/** OrderCashOutRequest fields for the Orders API. */
@Getter
@Builder
public class OrderCashOutRequest {

  /** Cash-out amount as a decimal string. */
  private String amount;

  /** Additional cash-out details. */
  private OrderCashOutAdditionalInfoRequest additionalInfo;
}
