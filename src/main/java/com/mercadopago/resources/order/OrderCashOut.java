package com.mercadopago.resources.order;

import lombok.Getter;

/** OrderCashOut fields for the Orders API. */
@Getter
public class OrderCashOut {

  /** Cash-out identifier. */
  private String id;

  /** Cash-out amount as a decimal string. */
  private String amount;

  /** Cash-out status. */
  private String status;

  /** Cash-out status detail. */
  private String statusDetail;

  /** External cash-out reference. */
  private String referenceId;

  /** Additional cash-out details. */
  private OrderCashOutAdditionalInfo additionalInfo;
}
