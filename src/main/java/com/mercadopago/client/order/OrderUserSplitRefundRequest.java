package com.mercadopago.client.order;

import lombok.Builder;
import lombok.Getter;

/** Split participant refund details for a Checkout Pro order. */
@Builder
@Getter
public class OrderUserSplitRefundRequest {

  /** Numeric identifier of the split participant to refund. */
  private Long userId;

  /** Amount to refund as a decimal string; omit for a full refund of this participant. */
  private String amount;
}
